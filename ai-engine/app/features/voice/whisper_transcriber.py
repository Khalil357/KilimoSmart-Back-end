import base64
import os
from typing import Optional
import httpx

from app.schemas import VoiceTranscribeRequest, VoiceTranscribeResponse


class SwahiliVoiceTranscriber:
    """
    Transcribes Swahili/English farmer voice notes (audio/webm, audio/ogg, audio/mp4, audio/wav)
    using Groq's free-tier Whisper Large v3 Turbo API when GROQ_API_KEY is configured,
    with a graceful structured response when running offline without a key.
    """

    GROQ_AUDIO_URL = "https://api.groq.com/openai/v1/audio/transcriptions"

    def __init__(self) -> None:
        self.default_model = os.getenv("GROQ_WHISPER_MODEL", "whisper-large-v3-turbo")

    def transcribe(self, req: VoiceTranscribeRequest, runtime_groq_key: Optional[str] = None) -> VoiceTranscribeResponse:
        api_key = (runtime_groq_key or req.groqApiKey or os.getenv("GROQ_API_KEY", "")).strip()
        raw_b64 = req.audioDataUrl.split("base64,", 1)[1] if "base64," in req.audioDataUrl else req.audioDataUrl
        try:
            audio_bytes = base64.b64decode(raw_b64.strip())
        except Exception:
            return VoiceTranscribeResponse(
                transcript="",
                language=req.lang,
                provider="invalid-audio",
                warningSw="Sauti haikuweza kusomwa. Tafadhali rekodi tena.",
                warningEn="Could not decode audio recording. Please try recording again.",
            )

        if len(audio_bytes) < 200:
            return VoiceTranscribeResponse(
                transcript="",
                language=req.lang,
                provider="too-short",
                warningSw="Sauti ni fupi sana. Shikilia kitufe na zungumza wazi.",
                warningEn="Recording is too short. Hold and speak clearly.",
            )

        if not api_key:
            return VoiceTranscribeResponse(
                transcript="",
                language=req.lang,
                provider="whisper-key-not-configured",
                warningSw="Weka ufunguo wa bure wa Groq (GROQ_API_KEY) kwenye Mifumo ili kuwasha tafsiri ya sauti ya Kiswahili (Whisper).",
                warningEn="Add a free Groq key (GROQ_API_KEY) in Admin settings to enable Whisper Swahili voice transcription.",
            )

        mime = req.mimeType or "audio/webm"
        ext = "webm"
        if "ogg" in mime:
            ext = "ogg"
        elif "mp4" in mime or "m4a" in mime:
            ext = "m4a"
        elif "wav" in mime:
            ext = "wav"

        lang_code = "sw" if (req.lang or "sw").lower().startswith("sw") else "en"
        try:
            with httpx.Client(timeout=20.0) as client:
                resp = client.post(
                    self.GROQ_AUDIO_URL,
                    headers={"Authorization": f"Bearer {api_key}"},
                    data={
                        "model": self.default_model,
                        "language": lang_code,
                        "response_format": "json",
                    },
                    files={"file": (f"voice.{ext}", audio_bytes, mime)},
                )
            if resp.status_code == 200:
                text = resp.json().get("text", "").strip()
                return VoiceTranscribeResponse(
                    transcript=text,
                    language=lang_code,
                    provider=f"groq-{self.default_model}",
                )
            return VoiceTranscribeResponse(
                transcript="",
                language=lang_code,
                provider=f"groq-error-{resp.status_code}",
                warningSw="Huduma ya sauti imeshindwa kwa sasa. Jaribu tena au andika swali.",
                warningEn="Voice transcription service returned an error. Please retry or type your question.",
            )
        except Exception:
            return VoiceTranscribeResponse(
                transcript="",
                language=lang_code,
                provider="groq-network-error",
                warningSw="Mtandao wa kutafsiri sauti haupatikani sasa hivi.",
                warningEn="Voice transcription network is currently unreachable.",
            )
