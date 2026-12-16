from typing import List, Optional
from pydantic import BaseModel, Field


class DiagnoseRequest(BaseModel):
    caseType: str = Field(default="CROP_DIAGNOSIS", description="CROP_DIAGNOSIS or PEMBEJEO_CHECK")
    cropName: str = Field(default="Mahindi (Maize)")
    region: str = Field(default="Morogoro")
    farmerNotes: Optional[str] = ""
    imageDataUrl: Optional[str] = None
    sprayWeatherAdvisorySw: Optional[str] = ""


class DiagnosisPrediction(BaseModel):
    diagnosisNameSw: str
    diagnosisNameEn: str
    category: str
    confidenceScore: int
    severity: str
    summarySw: str
    summaryEn: str
    organicActionSw: str
    organicActionEn: str
    verifiedChemicalSw: str
    verifiedChemicalEn: str
    bombaDosageAndPhi: str
    safetyOrFakeWarningSw: str
    safetyOrFakeWarningEn: str
    citations: str
    qualityWarningSw: Optional[str] = None
    qualityWarningEn: Optional[str] = None
    engineMode: str = "onnx-or-hybrid-rag"


class RagQueryRequest(BaseModel):
    question: str
    cropName: Optional[str] = ""
    region: Optional[str] = "Morogoro"
    lang: str = "sw"
    topK: int = 2


class RagQueryResponse(BaseModel):
    answer: str
    citations: List[str]
    matchedGuideIds: List[str]
    retrievalScores: List[float]
    engineMode: str


class VoiceTranscribeRequest(BaseModel):
    audioDataUrl: str
    mimeType: str = "audio/webm"
    lang: str = "sw"
    groqApiKey: Optional[str] = None


class VoiceTranscribeResponse(BaseModel):
    transcript: str
    language: str
    provider: str
    warningSw: Optional[str] = None
    warningEn: Optional[str] = None


class HealthResponse(BaseModel):
    status: str
    onnxModelLoaded: bool
    ragDocumentsLoaded: int
    tpriIngredientsLoaded: int
