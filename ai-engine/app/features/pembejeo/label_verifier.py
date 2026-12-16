import json
import re
from datetime import date
from pathlib import Path
from typing import Any, Dict, List, Optional

from app.features.vision.quality_gate import assess_image_quality, decode_data_url_image
from app.schemas import DiagnoseRequest, DiagnosisPrediction


class PembejeoLabelVerifier:
    """
    Verifies Tanzanian agro-input labels (TOSCI seeds, TPRI pesticides, TFRA fertilizers):
    - Checks counterfeit red flags (re-stitched sacks, loose scooped grain, missing TOSCI/TPRI tags)
    - Parses expiry dates (EXP YYYY-MM / MM-YYYY)
    - Checks active-ingredient vs. target-problem mismatches (e.g. fungicide sold for viral disease)
    """

    EXPIRY_PATTERN = re.compile(r"(?:exp|expire|mwisho)[^\d]{0,6}(20\d{2})[-/](\d{1,2})", re.IGNORECASE)

    def __init__(self, registry_path: Path) -> None:
        raw = json.loads(registry_path.read_text(encoding="utf-8"))
        self.ingredients: List[Dict[str, Any]] = raw.get("activeIngredients", [])
        self.red_flags: List[str] = raw.get("counterfeitRedFlags", [])

    def _find_ingredient(self, text_lower: str) -> Optional[Dict[str, Any]]:
        for ing in self.ingredients:
            if ing["name"].lower() in text_lower:
                return ing
            for alias in ing.get("aliases", []):
                if alias.lower() in text_lower:
                    return ing
        return None

    def _check_expired(self, text: str) -> bool:
        m = self.EXPIRY_PATTERN.search(text or "")
        if not m:
            return False
        year, month = int(m.group(1)), int(m.group(2))
        today = date.today()
        return (year < today.year) or (year == today.year and month < today.month)

    def verify(self, req: DiagnoseRequest) -> DiagnosisPrediction:
        notes = req.farmerNotes or ""
        notes_lower = notes.lower()

        quality_sw = None
        quality_en = None
        if req.imageDataUrl:
            img = decode_data_url_image(req.imageDataUrl)
            if img is not None:
                q = assess_image_quality(img)
                quality_sw = q.warning_sw
                quality_en = q.warning_en

        triggered_flags = [flag for flag in self.red_flags if flag in notes_lower]
        expired = self._check_expired(notes)
        matched_ing = self._find_ingredient(notes_lower)

        # Check viral/pest mismatch (e.g., fungicide sold for viral leaf curl or Fall Armyworm)
        viral_mention = any(k in notes_lower for k in ("virusi", "viral", "mln", "batobato", "kujikunja"))
        worm_mention = any(k in notes_lower for k in ("viwavijeshi", "armyworm", "kantangaze", "tuta"))
        wrong_input_mismatch = (
            matched_ing is not None
            and matched_ing["type"] == "FUNGICIDE"
            and (viral_mention or worm_mention)
        )
        tuta_pyrethroid_mismatch = (
            matched_ing is not None
            and matched_ing["type"] == "PYRETHROID_INSECTICIDE"
            and any(k in notes_lower for k in ("kantangaze", "tuta"))
        )

        if triggered_flags or expired or wrong_input_mismatch or tuta_pyrethroid_mismatch:
            reasons_sw = []
            reasons_en = []
            if triggered_flags:
                reasons_sw.append("Dalili za pembejeo feki au isiyo na lebo halali ya TOSCI/TPRI.")
                reasons_en.append("Counterfeit red flags detected (missing intact TOSCI/TPRI label or loose repackaging).")
            if expired:
                reasons_sw.append("Tarehe ya matumizi (EXP) imekwisha muda wake!")
                reasons_en.append("Product expiry date (EXP) has already passed!")
            if wrong_input_mismatch and matched_ing:
                reasons_sw.append(
                    f"{matched_ing['name']} ni dawa ya UKUNGU (Fungicide)—haitibu virusi wala viwavijeshi!"
                )
                reasons_en.append(
                    f"{matched_ing['name']} is a FUNGICIDE—it will NOT cure viral diseases or insect caterpillars!"
                )
            if tuta_pyrethroid_mismatch and matched_ing:
                reasons_sw.append(matched_ing.get("resistanceWarningSw", "Kantangaze ana usugu kwa dawa hii."))
                reasons_en.append(matched_ing.get("resistanceWarningEn", "Tuta absoluta is resistant to this pyrethroid."))

            return DiagnosisPrediction(
                diagnosisNameSw="TAHADHARI: Usinunue Pembejeo Hii Kabla ya Uhakiki!",
                diagnosisNameEn="ALERT: Do Not Buy This Input Before Verification!",
                category="SUSPICIOUS_INPUT",
                confidenceScore=91,
                severity="CRITICAL",
                summarySw=" ".join(reasons_sw),
                summaryEn=" ".join(reasons_en),
                organicActionSw="Nunua tu kwenye Duka la Pembejeo lililosajiliwa rasmi na dai risiti yenye namba ya kundi (Lot/Batch).",
                organicActionEn="Purchase only from licensed agro-dealers and request a receipt listing product name and Lot/Batch number.",
                verifiedChemicalSw="Kwa mbegu: kwangua lebo ya TOSCI na hakiki kwa SMS. Kwa dawa: kagua namba ya usajili ya TPRI na kiambato hai sahihi.",
                verifiedChemicalEn="For seeds: scratch the TOSCI tag and verify via SMS. For chemicals: verify TPRI registration and target active ingredient.",
                bombaDosageAndPhi="USIPULIZE dawa isiyolingana na tatizo au iliyoisha muda (EXP)",
                safetyOrFakeWarningSw="Okoa pesa zako: kataa mbegu za kupima kwenye kopo na dawa zilizofutika tarehe.",
                safetyOrFakeWarningEn="Protect your cash: refuse loose scooped seeds and smudged/expired bottles.",
                citations="TOSCI (Seed Act), TPRI & TFRA Tanzania",
                qualityWarningSw=quality_sw,
                qualityWarningEn=quality_en,
                engineMode="local-ml-pembejeo-verifier",
            )

        if matched_ing:
            return DiagnosisPrediction(
                diagnosisNameSw=f"Kiambato Kilichosajiliwa (TPRI): {matched_ing['name']}",
                diagnosisNameEn=f"TPRI-Registered Active Ingredient: {matched_ing['name']}",
                category="AUTHENTIC_INPUT",
                confidenceScore=88,
                severity="LOW",
                summarySw=f"{matched_ing['name']} ({matched_ing['type']}) kinafaa kwa: {', '.join(matched_ing['targets'])}.",
                summaryEn=f"{matched_ing['name']} ({matched_ing['type']}) targets: {', '.join(matched_ing['targets'])}.",
                organicActionSw="Vaa vifaa kinga (barakoa, glovu, buti) na usipulize wakati wa upepo mkali au mvua.",
                organicActionEn="Wear protective gear (mask, gloves, boots) and avoid spraying before rain or high wind.",
                verifiedChemicalSw=f"Hakikisha chupa ina sili isiyofunguliwa, namba ya TPRI na tarehe halali ya kuisha muda.",
                verifiedChemicalEn="Confirm the bottle seal is unbroken, carries a TPRI registration number, and has a valid EXP date.",
                bombaDosageAndPhi=matched_ing["bomba20L"],
                safetyOrFakeWarningSw="Dai risiti rasmi ya duka la pembejeo kila unaponunua.",
                safetyOrFakeWarningEn="Always collect an official receipt from the licensed agro-dealer.",
                citations="TPRI Registered Pesticides List Tanzania",
                qualityWarningSw=quality_sw,
                qualityWarningEn=quality_en,
                engineMode="local-ml-pembejeo-verifier",
            )

        return DiagnosisPrediction(
            diagnosisNameSw="Mwongozo wa Uhakiki wa Pembejeo (TOSCI / TPRI / TFRA)",
            diagnosisNameEn="Agro-Input Verification Checklist (TOSCI / TPRI / TFRA)",
            category="AUTHENTIC_INPUT",
            confidenceScore=82,
            severity="MODERATE",
            summarySw=f"Kabla ya kulipa pesa kwa pembejeo ya {req.cropName}, hakikisha lebo ya TOSCI/TPRI haijafunguliwa na tarehe ya mwisho (EXP) bado ipo.",
            summaryEn=f"Before paying cash for {req.cropName} inputs, verify the intact TOSCI/TPRI tag, unbroken seal, and valid EXP date.",
            organicActionSw="Epuka mbegu za kupima wazi kwenye kopo au mifuko iliyoshonwa upya kwa mkono.",
            organicActionEn="Avoid loose scooped grain sold as hybrid seed or hand-restitched fertilizer bags.",
            verifiedChemicalSw="Taja jina la kiambato hai (mfano: Emamectin, Mancozeb, Chlorantraniliprole) ili mfumo uhakiki kama kinatibu tatizo lako.",
            verifiedChemicalEn="Include the active ingredient name (e.g., Emamectin, Mancozeb, Chlorantraniliprole) to verify exact pest/disease match.",
            bombaDosageAndPhi="Angalia rangi ya tahadhari ya TPRI chini ya chupa na fuata siku za kusubiri (PHI)",
            safetyOrFakeWarningSw="Ukihisi pembejeo ni feki, ripoti kwa Afisa Ugani wa kata au TOSCI/TPRI.",
            safetyOrFakeWarningEn="Report suspected counterfeit inputs to your Ward Extension Officer or TOSCI/TPRI.",
            citations="TOSCI, TPRI & TFRA Tanzania",
            qualityWarningSw=quality_sw,
            qualityWarningEn=quality_en,
            engineMode="local-ml-pembejeo-verifier",
        )
