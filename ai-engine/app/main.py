from pathlib import Path
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.features.pembejeo.label_verifier import PembejeoLabelVerifier
from app.features.rag.semantic_rag import SemanticAgronomyRag
from app.features.vision.onnx_classifier import CropVisionClassifier
from app.features.voice.whisper_transcriber import SwahiliVoiceTranscriber
from app.schemas import (
    DiagnoseRequest,
    DiagnosisPrediction,
    HealthResponse,
    RagQueryRequest,
    RagQueryResponse,
    VoiceTranscribeRequest,
    VoiceTranscribeResponse,
)

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
MODELS_DIR = BASE_DIR / "models"

rag_engine = SemanticAgronomyRag(DATA_DIR / "tari_knowledge_base.json")
vision_classifier = CropVisionClassifier(MODELS_DIR, rag_engine)
pembejeo_verifier = PembejeoLabelVerifier(DATA_DIR / "tpri_registry.json")
voice_transcriber = SwahiliVoiceTranscriber()

app = FastAPI(
    title="KilimoSmart AI Engine",
    description="ONNX Crop Vision, Pembejeo Label Verifier & Swahili/English Semantic RAG",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(
        status="ok",
        onnxModelLoaded=vision_classifier.is_onnx_loaded,
        ragDocumentsLoaded=len(rag_engine.documents),
        tpriIngredientsLoaded=len(pembejeo_verifier.ingredients),
    )


@app.post("/vision/diagnose", response_model=DiagnosisPrediction)
def diagnose(req: DiagnoseRequest) -> DiagnosisPrediction:
    if req.caseType.upper() == "PEMBEJEO_CHECK":
        return pembejeo_verifier.verify(req)
    return vision_classifier.diagnose(req)


@app.post("/pembejeo/verify", response_model=DiagnosisPrediction)
def verify_pembejeo(req: DiagnoseRequest) -> DiagnosisPrediction:
    return pembejeo_verifier.verify(req)


@app.post("/rag/query", response_model=RagQueryResponse)
def rag_query(req: RagQueryRequest) -> RagQueryResponse:
    return rag_engine.answer_query(req)


@app.post("/voice/transcribe", response_model=VoiceTranscribeResponse)
def transcribe_voice(req: VoiceTranscribeRequest) -> VoiceTranscribeResponse:
    return voice_transcriber.transcribe(req)
