import json
from pathlib import Path
from typing import Dict, List, Optional, Tuple
import numpy as np
from PIL import Image

try:
    import onnxruntime as ort
except ImportError:
    ort = None  # type: ignore

from app.features.vision.quality_gate import ImageQualityReport, assess_image_quality, decode_data_url_image
from app.features.rag.semantic_rag import SemanticAgronomyRag
from app.schemas import DiagnoseRequest, DiagnosisPrediction


class CropVisionClassifier:
    """
    Runs real ONNX MobileNetV3 inference when models/crop_disease_mobilenetv3.onnx is present,
    and falls back to HSV visual-symptom cues fused with Multilingual Semantic RAG otherwise.
    """

    def __init__(self, models_dir: Path, rag: SemanticAgronomyRag) -> None:
        self.models_dir = models_dir
        self.rag = rag
        self.session = None
        self.class_labels: List[str] = []
        self._try_load_onnx()

    def _try_load_onnx(self) -> None:
        model_path = self.models_dir / "crop_disease_mobilenetv3.onnx"
        labels_path = self.models_dir / "class_labels.json"
        if ort is not None and model_path.exists() and labels_path.exists():
            self.session = ort.InferenceSession(str(model_path), providers=["CPUExecutionProvider"])
            self.class_labels = json.loads(labels_path.read_text(encoding="utf-8"))

    @property
    def is_onnx_loaded(self) -> bool:
        return self.session is not None and len(self.class_labels) > 0

    def _predict_onnx(self, img: Image.Image) -> Optional[Tuple[str, int]]:
        if not self.is_onnx_loaded or self.session is None:
            return None
        resized = img.resize((224, 224))
        arr = np.asarray(resized, dtype=np.float32) / 255.0
        mean = np.array([0.485, 0.456, 0.406], dtype=np.float32)
        std = np.array([0.229, 0.224, 0.225], dtype=np.float32)
        arr = (arr - mean) / std
        tensor = np.transpose(arr, (2, 0, 1))[np.newaxis, :, :, :]

        input_name = self.session.get_inputs()[0].name
        logits = self.session.run(None, {input_name: tensor})[0][0]
        exp_logits = np.exp(logits - np.max(logits))
        probs = exp_logits / np.sum(exp_logits)
        top_idx = int(np.argmax(probs))
        confidence = int(round(float(probs[top_idx]) * 100))
        label = self.class_labels[top_idx] if top_idx < len(self.class_labels) else "unknown"
        return label, confidence

    def diagnose(self, req: DiagnoseRequest) -> DiagnosisPrediction:
        quality: Optional[ImageQualityReport] = None
        onnx_label: Optional[str] = None
        onnx_conf: Optional[int] = None
        visual_cue_terms: List[str] = []

        if req.imageDataUrl:
            img = decode_data_url_image(req.imageDataUrl)
            if img is not None:
                quality = assess_image_quality(img)
                if quality.valid and self.is_onnx_loaded:
                    pred = self._predict_onnx(img)
                    if pred is not None:
                        onnx_label, onnx_conf = pred
                # Extract color symptom cues for hybrid visual+text retrieval
                if quality.yellow_ratio >= 0.14:
                    visual_cue_terms.append("manjano yellow chlorosis nitrogen")
                if quality.brown_dark_ratio >= 0.16:
                    visual_cue_terms.append("bakajani kahawia madoa blight fungal")

        query_parts = [req.farmerNotes or "", req.cropName or ""]
        if onnx_label:
            query_parts.append(onnx_label.replace("_", " "))
        query_parts.extend(visual_cue_terms)
        combined_query = " ".join(p for p in query_parts if p).strip()

        matches = self.rag.retrieve(combined_query, crop_hint=req.cropName, top_k=1)
        guide, sim_score = matches[0]

        if onnx_conf is not None:
            confidence = onnx_conf
            engine_mode = "onnx-mobilenetv3+tari-rag"
        else:
            base_conf = 68 + int(min(26, round(sim_score * 32)))
            if quality and not quality.valid:
                base_conf = min(base_conf, 58)
            confidence = max(55, min(94, base_conf))
            engine_mode = "hybrid-cv-hsv+semantic-rag" if quality else "semantic-rag-engine"

        return DiagnosisPrediction(
            diagnosisNameSw=guide["titleSw"],
            diagnosisNameEn=guide["titleEn"],
            category=guide["category"],
            confidenceScore=confidence,
            severity=guide["severity"],
            summarySw=f"Uchambuzi ({req.region}): {guide['symptomsSw']}",
            summaryEn=f"Analysis ({req.region}): {guide['symptomsEn']}",
            organicActionSw=guide["organicActionSw"],
            organicActionEn=guide["organicActionEn"],
            verifiedChemicalSw=guide["verifiedChemicalSw"],
            verifiedChemicalEn=guide["verifiedChemicalEn"],
            bombaDosageAndPhi=guide["bombaDosageAndPhi"],
            safetyOrFakeWarningSw=guide["safetyOrFakeWarningSw"],
            safetyOrFakeWarningEn=guide["safetyOrFakeWarningEn"],
            citations=guide["citations"],
            qualityWarningSw=quality.warning_sw if quality else None,
            qualityWarningEn=quality.warning_en if quality else None,
            engineMode=engine_mode,
        )
