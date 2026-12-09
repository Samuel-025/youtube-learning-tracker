"""Auto and manual notes generation.
Uses Groq REST API via requests (no groq SDK).
"""

import os
from typing import Optional

from core.groq_rest import groq_chat


class NotesGenerator:
    def __init__(self, provider: Optional[str] = None, api_key: Optional[str] = None):
        self.provider = provider or os.getenv("AI_PROVIDER", "groq").lower()
        self.api_key = api_key or os.getenv("GROQ_API_KEY")

    def generate_auto_notes(self, transcript: str, title: str = "") -> list[str]:
        """Generate structured study notes from transcript."""
        if not transcript.strip():
            return []

        if self.provider == "groq" and self.api_key:
            notes = self._ai_notes(transcript, title)
            if notes:
                return notes

        return self._basic_notes(transcript)

    def _ai_notes(self, transcript: str, title: str) -> list[str]:
        prompt = (
            "You are a learning assistant. From the transcript below, extract:\n"
            "- Key concepts and definitions\n"
            "- Important facts and figures\n"
            "- Action items or things to remember\n"
            "- Questions worth thinking about\n\n"
            "Format as bullet points starting with '- '.\n\n"
            f"Video: {title}\n\nTranscript (first 5000 chars):\n{transcript[:5000]}"
        )
        try:
            raw_text = groq_chat(
                [{"role": "user", "content": prompt}],
                max_tokens=1024,
                api_key=self.api_key,
            )
            return [
                line.strip()[1:].strip()
                for line in (raw_text or "").split("\n")
                if line.strip().startswith("-")
            ]
        except Exception:
            return []

    def _basic_notes(self, transcript: str) -> list[str]:
        sentences = [s.strip() for s in transcript.split(".") if len(s.strip()) > 60]
        return [s + "." for s in sentences[:8]]
