"""AI-powered and fallback summarizer — bullets + paragraph + Q&A.
Uses Groq REST API via requests (no groq SDK).
"""

import os
import re
from typing import Optional

from core.groq_rest import groq_chat

# Strip timestamp markers like [MM:SS], [H:MM:SS], [HH:MM:SS]
_TIMESTAMP_RE = re.compile(r"\[\d+:\d{2}(?::\d{2})?\]\s*")


class Summarizer:
    def __init__(self, provider: Optional[str] = None, api_key: Optional[str] = None):
        self.provider = provider or os.getenv("AI_PROVIDER", "groq").lower()
        self.api_key = api_key or os.getenv("GROQ_API_KEY")

    # ------------------------------------------------------------------ #
    #  Public API                                                          #
    # ------------------------------------------------------------------ #

    def summarize(self, transcript: str, title: str = "") -> tuple[list, str]:
        """Returns (bullet_points: list[str], paragraph: str)."""
        if not transcript.strip():
            return [], "No transcript available to summarize."

        if self.provider == "groq" and self.api_key:
            return self._summarize_groq(transcript, title)
        return self._summarize_basic(transcript)

    def answer_question(self, transcript: str, question: str, title: str = "") -> str:
        """Answer a question using transcript context."""
        if not transcript.strip():
            return "No transcript available to answer questions."

        prompt = self._build_qa_prompt(transcript, question, title)

        if self.provider == "groq" and self.api_key:
            try:
                return groq_chat([{"role": "user", "content": prompt}], max_tokens=512, api_key=self.api_key) or "No answer returned."
            except Exception:
                return self._basic_qa(transcript, question)

        return self._basic_qa(transcript, question)

    # ------------------------------------------------------------------ #
    #  Groq REST API implementation                                         #
    # ------------------------------------------------------------------ #

    def _summarize_groq(self, transcript: str, title: str) -> tuple[list, str]:
        try:
            prompt = self._build_prompt(transcript, title)
            content = groq_chat([{"role": "user", "content": prompt}], max_tokens=1024, api_key=self.api_key)
            return self._parse_response(content)
        except Exception:
            return self._summarize_basic(transcript)

    # ------------------------------------------------------------------ #
    #  Fallback (no AI)                                                    #
    # ------------------------------------------------------------------ #

    def _build_prompt(self, transcript: str, title: str) -> str:
        clean = self._clean_transcript(transcript)
        return (
            "You are a learning assistant. Summarize the following video transcript.\n"
            "Return ONLY a JSON object with two fields:\n"
            '  "bullets": ["bullet 1", "bullet 2", ...]  (5-8 concise bullets)\n'
            '  "paragraph": "A 3-5 sentence paragraph summary."\n\n'
            f"Video: {title}\n\nTranscript:\n{clean[:8000]}"
        )

    def _build_qa_prompt(self, transcript: str, question: str, title: str) -> str:
        clean = self._clean_transcript(transcript)
        return (
            "You are a learning assistant. Answer the question based only on the transcript.\n"
            "If the answer is not in the transcript, say so.\n\n"
            f"Video: {title}\n\nTranscript:\n{clean[:8000]}\n\nQuestion: {question}"
        )

    def _clean_transcript(self, transcript: str) -> str:
        return _TIMESTAMP_RE.sub("", transcript).strip()

    def _parse_response(self, text: str) -> tuple[list, str]:
        import json
        try:
            data = json.loads(text)
            bullets = data.get("bullets", [])
            paragraph = data.get("paragraph", "")
            if isinstance(bullets, list) and isinstance(paragraph, str):
                return bullets, paragraph
        except Exception:
            pass
        # Fallback: try to extract from markdown-like response
        return self._parse_markdown_response(text)

    def _parse_markdown_response(self, text: str) -> tuple[list, str]:
        bullets = []
        paragraph = ""
        for line in text.split("\n"):
            line = line.strip()
            if line.startswith("- ") or line.startswith("* "):
                bullets.append(line[2:].strip())
            elif line and not paragraph:
                paragraph = line
        if not bullets and paragraph:
            # Split paragraph into sentences for bullets
            sentences = [s.strip() for s in paragraph.split(".") if len(s.strip()) > 20]
            bullets = [s + "." for s in sentences[:5]]
        if not paragraph and bullets:
            paragraph = " ".join(bullets[:3])
        return bullets or ["Summary unavailable"], paragraph or "Summary unavailable"

    # ------------------------------------------------------------------ #
    #  Basic fallback (no AI)                                              #
    # ------------------------------------------------------------------ #

    def generate_flashcards(self, transcript: str, title: str = "") -> list[dict[str, str]]:
        """Generate 5-8 Q&A flashcards as [{'front': Q, 'back': A}]."""
        if not transcript.strip():
            return []
        if self.provider == "groq" and self.api_key:
            try:
                prompt = self._build_flashcard_prompt(transcript, title)
                raw = groq_chat([{"role": "user", "content": prompt}], max_tokens=1024, api_key=self.api_key)
                cards = self._parse_flashcard_response(raw)
                if cards:
                    return cards
            except Exception:
                pass
        return self._basic_flashcards(transcript)

    def _build_flashcard_prompt(self, transcript: str, title: str) -> str:
        max_chars = 6000
        clean = self._clean_transcript(transcript)
        trimmed = clean[:max_chars] + ("..." if len(clean) > max_chars else "")
        return (
            "You are a study assistant. Generate 5 to 8 high-yield study flashcards from the transcript.\n"
            "Format each card strictly as:\n"
            "Q: [Question]\n"
            "A: [Concise Answer]\n\n"
            f"Title: {title}\nTranscript:\n{trimmed}"
        )

    def _parse_flashcard_response(self, text: str) -> list[dict[str, str]]:
        cards: list[dict[str, str]] = []
        current_q = None
        for line in text.strip().split("\n"):
            line = line.strip()
            if line.upper().startswith("Q:"):
                current_q = line[2:].strip()
            elif line.upper().startswith("A:") and current_q:
                cards.append({"front": current_q, "back": line[2:].strip()})
                current_q = None
        return cards

    def _basic_flashcards(self, transcript: str) -> list[dict[str, str]]:
        clean = self._clean_transcript(transcript)
        sentences = [s.strip() for s in clean.replace("\n", " ").split(".") if len(s.strip()) > 30]
        cards = []
        for i in range(0, min(10, len(sentences) - 1), 2):
            cards.append({
                "front": f"Key Concept: {sentences[i][:80]}...?",
                "back": sentences[i+1] + "." if not sentences[i+1].endswith(".") else sentences[i+1]
            })
        return cards

    def _basic_qa(self, transcript: str, question: str) -> str:
        clean = self._clean_transcript(transcript)
        keywords = [w.lower() for w in question.split() if len(w) > 3]
        sentences = [s.strip() for s in clean.split(".") if s.strip()]
        matches = [s for s in sentences if any(k in s.lower() for k in keywords)]
        if matches:
            return ". ".join(matches[:3]) + "."
        return (
            "No relevant answer found in the transcript. "
            "Add a Groq API key in Settings for AI-powered answers."
        )

    def _summarize_basic(self, transcript: str) -> tuple[list, str]:
        clean = self._clean_transcript(transcript)
        sentences = [s.strip() for s in clean.replace("\n", " ").split(".") if len(s.strip()) > 30]
        bullets = [s + "." for s in sentences[:5]]
        paragraph = " ".join(sentences[:3]) + "."
        return bullets, paragraph
