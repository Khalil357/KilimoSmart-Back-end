import json
from pathlib import Path
from typing import Any, Dict, List, Tuple
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from app.schemas import RagQueryRequest, RagQueryResponse


class SemanticAgronomyRag:
    """
    Hybrid Swahili + English Semantic Retriever over Tanzanian TARI/TPRI/TOSCI guides.
    Uses character n-grams (handles Swahili Bantu noun-class prefixes like ki-/vi-, m-/mi-)
    combined with word n-grams via TF-IDF cosine similarity for instant $0 CPU retrieval.
    """

    def __init__(self, kb_path: Path) -> None:
        self.documents: List[Dict[str, Any]] = json.loads(kb_path.read_text(encoding="utf-8"))
        corpus = [self._doc_text(doc) for doc in self.documents]

        self.word_vectorizer = TfidfVectorizer(ngram_range=(1, 2), lowercase=True)
        self.char_vectorizer = TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5), lowercase=True)

        self.word_matrix = self.word_vectorizer.fit_transform(corpus)
        self.char_matrix = self.char_vectorizer.fit_transform(corpus)

    @staticmethod
    def _doc_text(doc: Dict[str, Any]) -> str:
        fields = [
            doc.get("crop", ""),
            doc.get("titleSw", ""),
            doc.get("titleEn", ""),
            doc.get("symptomsSw", ""),
            doc.get("symptomsEn", ""),
            doc.get("verifiedChemicalSw", ""),
            doc.get("verifiedChemicalEn", ""),
            doc.get("searchText", ""),
        ]
        return " ".join(fields)

    def retrieve(
        self,
        query: str,
        crop_hint: str = "",
        top_k: int = 2,
    ) -> List[Tuple[Dict[str, Any], float]]:
        full_query = f"{query or ''} {crop_hint or ''}".strip()
        if not full_query:
            return [(self.documents[0], 0.5)]

        q_word = self.word_vectorizer.transform([full_query])
        q_char = self.char_vectorizer.transform([full_query])

        word_scores = cosine_similarity(q_word, self.word_matrix)[0]
        char_scores = cosine_similarity(q_char, self.char_matrix)[0]
        combined = 0.55 * word_scores + 0.45 * char_scores

        # Gentle crop-name alignment boost so specific symptoms still dominate
        crop_lower = (crop_hint or "").lower().split("(")[0].strip()
        if crop_lower:
            for idx, doc in enumerate(self.documents):
                doc_crop = doc.get("crop", "").lower()
                if crop_lower in doc_crop or "mazao yote" in doc_crop:
                    combined[idx] += 0.04

        ranked_indices = np.argsort(combined)[::-1][: max(1, top_k)]
        return [(self.documents[int(i)], float(round(combined[int(i)], 4))) for i in ranked_indices]

    def answer_query(self, req: RagQueryRequest) -> RagQueryResponse:
        matches = self.retrieve(req.question, crop_hint=req.cropName or "", top_k=req.topK)
        top_doc, _ = matches[0]
        lang = (req.lang or "sw").lower()

        if lang == "en":
            answer = (
                f"Based on **{top_doc['citations']}**:\n\n"
                f"1. **Focus:** {top_doc['titleEn']} — {top_doc['symptomsEn']}\n"
                f"2. **Low-cost / organic step:** {top_doc['organicActionEn']}\n"
                f"3. **Verified TPRI/TFRA input:** {top_doc['verifiedChemicalEn']} ({top_doc['bombaDosageAndPhi']})\n"
                f"4. **Money-saver warning:** {top_doc['safetyOrFakeWarningEn']}"
            )
        else:
            answer = (
                f"Kwa mujibu wa **{top_doc['citations']}**:\n\n"
                f"1. **Uchambuzi:** {top_doc['titleSw']} — {top_doc['symptomsSw']}\n"
                f"2. **Hatua ya asili / gharama nafuu:** {top_doc['organicActionSw']}\n"
                f"3. **Pembejeo halali (TPRI/TFRA):** {top_doc['verifiedChemicalSw']} ({top_doc['bombaDosageAndPhi']})\n"
                f"4. **Tahadhari ya pesa:** {top_doc['safetyOrFakeWarningSw']}"
            )

        return RagQueryResponse(
            answer=answer,
            citations=[doc["citations"] for doc, _ in matches],
            matchedGuideIds=[doc["id"] for doc, _ in matches],
            retrievalScores=[score for _, score in matches],
            engineMode="local-ml-semantic-rag",
        )
