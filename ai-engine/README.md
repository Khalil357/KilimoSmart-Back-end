# KilimoSmart AI Engine (`ai-engine/`)

Dedicated Python FastAPI ML microservice powering KilimoSmart's core AI pipelines at **$0 cost**:

1. **Crop Vision Pipeline (`/vision/diagnose`)** — Image quality gate (blur & lighting check), HSV leaf-health feature extraction, and **ONNX Runtime** MobileNetV3 inference (auto-loads `models/crop_disease_mobilenetv3.onnx` when present).
2. **Pembejeo Verifier (`/pembejeo/verify`)** — Active-ingredient vs. target-problem matching, expiry date detection, and TOSCI/TPRI counterfeit red-flag analysis.
3. **Swahili + English Semantic RAG (`/rag/query`)** — Morphological char+word n-gram cosine retrieval (with optional `sentence-transformers` multilingual embeddings) grounded in Tanzanian TARI, TPRI, TOSCI, and TFRA manuals.

## Quick Start (Local CPU)
```bash
cd ai-engine
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload
```

## Run Tests
```bash
cd ai-engine
.venv/bin/pytest -v
```

## Train Real ONNX Crop Vision Model (Free Google Colab / Kaggle T4 GPU)
```bash
python training/train_crop_vision_onnx.py \
  --data-dir /path/to/plantvillage_tz_dataset \
  --epochs 12 \
  --output-dir models
```
Drop the exported `models/crop_disease_mobilenetv3.onnx` and `models/class_labels.json` into `ai-engine/models/` and restart Uvicorn — ONNX inference activates automatically.
