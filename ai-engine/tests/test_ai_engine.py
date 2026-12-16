import base64
import io
from fastapi.testclient import TestClient
from PIL import Image

from app.main import app

client = TestClient(app)


def _make_test_data_url(color=(60, 140, 50), size=(240, 240)) -> str:
    img = Image.new("RGB", size, color=color)
    # Draw crisp high-contrast texture so sharpness gate passes
    for x in range(0, size[0], 8):
        for y in range(0, size[1], 8):
            img.putpixel((x, y), (220, 200, 40))
    buf = io.BytesIO()
    img.save(buf, format="JPEG")
    encoded = base64.b64encode(buf.getvalue()).decode("ascii")
    return f"data:image/jpeg;base64,{encoded}"


def test_health_endpoint():
    res = client.get("/health")
    assert res.status_code == 200
    body = res.json()
    assert body["status"] == "ok"
    assert body["ragDocumentsLoaded"] >= 7
    assert body["tpriIngredientsLoaded"] >= 5


def test_vision_diagnose_swahili_fall_armyworm():
    res = client.post(
        "/vision/diagnose",
        json={
            "caseType": "CROP_DIAGNOSIS",
            "cropName": "Mahindi (Maize)",
            "region": "Mbeya",
            "farmerNotes": "Majani ya katikati yana matundu na unga wa mbao (viwavijeshi)",
            "imageDataUrl": _make_test_data_url(),
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert "Kiwavijeshi" in body["diagnosisNameSw"]
    assert body["category"] == "INSECT_PEST"
    assert body["confidenceScore"] >= 70


def test_vision_quality_gate_flags_dark_photo():
    dark_img = Image.new("RGB", (200, 200), color=(5, 5, 5))
    buf = io.BytesIO()
    dark_img.save(buf, format="JPEG")
    dark_url = "data:image/jpeg;base64," + base64.b64encode(buf.getvalue()).decode("ascii")

    res = client.post(
        "/vision/diagnose",
        json={
            "caseType": "CROP_DIAGNOSIS",
            "cropName": "Nyanya (Tomatoes)",
            "region": "Morogoro",
            "farmerNotes": "Mabaka meusi kwenye majani",
            "imageDataUrl": dark_url,
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["qualityWarningSw"] is not None
    assert "giza" in body["qualityWarningSw"].lower()


def test_pembejeo_verifier_catches_fungicide_for_virus_and_expired():
    res = client.post(
        "/pembejeo/verify",
        json={
            "caseType": "PEMBEJEO_CHECK",
            "cropName": "Mahindi (Maize)",
            "region": "Dodoma",
            "farmerNotes": "Muuzaji amenipa Mancozeb kutibu virusi vya MLN, EXP 2024-05",
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["category"] == "SUSPICIOUS_INPUT"
    assert "Mancozeb" in body["summaryEn"]


def test_rag_semantic_query_swahili_and_english():
    res_sw = client.post(
        "/rag/query",
        json={
            "question": "Majani ya mahindi yanakuwa zambarau Mbeya nifanyeje?",
            "cropName": "Mahindi",
            "lang": "sw",
        },
    )
    assert res_sw.status_code == 200
    assert "TZ-NUTRIENT-NP" in res_sw.json()["matchedGuideIds"]

    res_en = client.post(
        "/rag/query",
        json={
            "question": "My tomatoes have silvery mines and holes in the fruit",
            "cropName": "Tomatoes",
            "lang": "en",
        },
    )
    assert res_en.status_code == 200
    assert "TZ-TOMATO-TUTA" in res_en.json()["matchedGuideIds"]


def test_voice_transcribe_handles_missing_key_gracefully():
    dummy_audio = base64.b64encode(b"\x00" * 512).decode("ascii")
    res = client.post(
        "/voice/transcribe",
        json={
            "audioDataUrl": f"data:audio/webm;base64,{dummy_audio}",
            "mimeType": "audio/webm",
            "lang": "sw",
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["language"] == "sw"
    assert body["provider"] in ("whisper-key-not-configured", "groq-whisper-large-v3-turbo")
