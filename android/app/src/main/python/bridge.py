"""Bridge module: wraps core.* functionality and returns JSON strings for Kotlin."""

import json
import sys
import os

# Ensure core/ and models/ are importable
sys.path.insert(0, os.path.dirname(__file__))

from core.transcript_extractor import TranscriptExtractor
from core.summarizer import Summarizer
from core.notes_generator import NotesGenerator
from core.youtube_fetcher import YouTubeFetcher
from core.exporters import export_anki_csv, export_obsidian_markdown
from core.storage import Storage
from core.settings_store import SettingsStore
from models.video import Video

# Global instances
_transcript_extractor = TranscriptExtractor()
_summarizer = None  # created per-call with provider/api_key
_notes_generator = None
_youtube_fetcher = None
_storage = Storage()
_settings_store = SettingsStore()


def extract_transcript(video_id: str) -> str:
    """Extract transcript for video_id. Returns JSON string."""
    try:
        text, source = _transcript_extractor.extract(video_id)
        return json.dumps({"text": text, "source": source})
    except Exception as e:
        return json.dumps({"text": "", "source": f"error: {e}"})


def extract_transcript_from_file(file_path: str) -> str:
    """Extract transcript from uploaded file. Returns JSON string."""
    try:
        text, source = _transcript_extractor.from_file(file_path)
        return json.dumps({"text": text, "source": source})
    except Exception as e:
        return json.dumps({"text": "", "source": f"error: {e}"})


def summarize(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Summarize transcript. Returns JSON string with bullets and paragraph."""
    global _summarizer
    try:
        _summarizer = Summarizer(provider=provider, api_key=api_key)
        bullets, paragraph = _summarizer.summarize(transcript, title)
        return json.dumps({"bullets": bullets, "paragraph": paragraph})
    except Exception as e:
        return json.dumps({"bullets": [], "paragraph": f"Error: {e}"})


def generate_flashcards(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Generate flashcards. Returns JSON string list of {question, answer, timestamp}."""
    global _summarizer
    try:
        _summarizer = Summarizer(provider=provider, api_key=api_key)
        flashcards = _summarizer.generate_flashcards(transcript, title)
        return json.dumps([{"question": fc["front"], "answer": fc["back"], "timestamp": fc.get("timestamp", "")} for fc in flashcards])
    except Exception as e:
        return json.dumps([])


def generate_notes(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Generate notes. Returns JSON string list of notes."""
    global _notes_generator
    try:
        _notes_generator = NotesGenerator(provider=provider, api_key=api_key)
        notes = _notes_generator.generate_auto_notes(transcript, title)
        return json.dumps({"notes": notes})
    except Exception as e:
        return json.dumps({"notes": []})


def fetch_video_metadata(url: str) -> str:
    """Fetch YouTube video metadata. Returns JSON string."""
    global _youtube_fetcher
    try:
        if _youtube_fetcher is None:
            _youtube_fetcher = YouTubeFetcher()
        video = _youtube_fetcher.fetch_video(url)
        return json.dumps({
            "videoId": video.video_id,
            "title": video.title,
            "channel": video.channel,
            "thumbnailUrl": video.thumbnail_url,
            "publishedAt": video.published_at,
            "duration": video.duration,
            "durationSec": video.duration_sec,
            "tags": video.tags
        })
    except Exception as e:
        return json.dumps({
            "videoId": "",
            "title": "",
            "channel": "",
            "thumbnailUrl": "",
            "publishedAt": "",
            "duration": "",
            "durationSec": 0,
            "tags": []
        })


def export_anki(video_ids: list) -> str:
    """Export videos to Anki CSV. Returns JSON string."""
    try:
        videos = []
        for vid in video_ids:
            v = _storage.get_video(vid)
            if v is not None:
                videos.append(v)
        return json.dumps(export_anki_csv(videos))
    except Exception as e:
        return json.dumps(f"Error: {e}")


def export_obsidian(video_ids: list) -> str:
    """Export videos to Obsidian Markdown. Returns JSON string."""
    try:
        videos = []
        for vid in video_ids:
            v = _storage.get_video(vid)
            if v is not None:
                videos.append(v)
        return json.dumps(export_obsidian_markdown(videos))
    except Exception as e:
        return json.dumps(f"Error: {e}")


def get_setting(key: str, default: str = "") -> str:
    """Get setting value. Returns JSON string."""
    try:
        return json.dumps(_settings_store.get(key, default))
    except Exception:
        return json.dumps(default)


def set_setting(key: str, value: str) -> str:
    """Set setting value. Returns JSON string."""
    try:
        _settings_store.set(key, value)
        return json.dumps(True)
    except Exception:
        return json.dumps(False)
