"""Bridge module: wraps core.* functionality and returns JSON strings for Kotlin."""

import json
import sys
import os

# Ensure core/ and models/ are importable
sys.path.insert(0, os.path.dirname(__file__))

# Chaquopy sets TMPDIR but does not create it; make sure it exists
import tempfile
_tmp = os.environ.get("TMPDIR") or os.path.join(os.environ.get("HOME", "."), "tmp")
os.makedirs(_tmp, exist_ok=True)
os.environ["TMPDIR"] = _tmp
tempfile.tempdir = _tmp


from core.transcript_extractor import TranscriptExtractor
from core.summarizer import Summarizer
from core.notes_generator import NotesGenerator
from core.youtube_fetcher import YouTubeFetcher
from core.exporters import export_anki_csv, export_obsidian_markdown
from core.storage import Storage
from core.settings_store import SettingsStore
from models.video import Video

# Global instances.
# On Android, Chaquopy sets HOME to the app's internal files directory, which is
# writable and persistent. Storage and SettingsStore must never write inside the
# packaged Python source directories.
_HOME = os.environ.get("HOME") or os.path.dirname(os.path.abspath(__file__))

_transcript_extractor = TranscriptExtractor()
_summarizer = None  # created per-call with provider/api_key
_notes_generator = None
_youtube_fetcher = None
_storage = Storage(os.path.join(_HOME, "videos.json"))
_settings_store = None  # created lazily via _get_settings_store()


def _get_settings_store() -> SettingsStore:
    global _settings_store
    if _settings_store is None:
        _settings_store = SettingsStore(os.path.join(_HOME, "settings.json"))
    return _settings_store


def _with_timeout(fn, seconds, *args):
    """Run fn in a thread and give up after `seconds` instead of hanging the UI."""
    import threading
    box = {}
    def _run():
        try:
            box["v"] = fn(*args)
        except Exception as e:
            box["e"] = e
    th = threading.Thread(target=_run, daemon=True)
    th.start()
    th.join(seconds)
    if th.is_alive():
        raise TimeoutError("Timed out after %d seconds" % seconds)
    if "e" in box:
        raise box["e"]
    return box["v"]


def extract_transcript(video_id: str) -> str:
    """Extract transcript for video_id. Returns JSON string."""
    try:
        text, source = _with_timeout(_transcript_extractor.extract, 75, video_id)
        return json.dumps({"text": text, "source": source})
    except Exception as e:
        return json.dumps({"error": f"{type(e).__name__}: {e}"})


def extract_transcript_from_file(file_path: str) -> str:
    """Extract transcript from uploaded file. Returns JSON string."""
    try:
        text, source = _transcript_extractor.from_file(file_path)
        return json.dumps({"text": text, "source": source})
    except Exception as e:
        return json.dumps({"error": f"{type(e).__name__}: {e}"})


def summarize(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Summarize transcript. Returns JSON string with bullets and paragraph."""
    global _summarizer
    try:
        _summarizer = Summarizer(provider=provider, api_key=api_key)
        bullets, paragraph = _summarizer.summarize(transcript, title)
        return json.dumps({"bullets": bullets, "paragraph": paragraph})
    except Exception as e:
        return json.dumps({"error": f"{type(e).__name__}: {e}"})


def generate_flashcards(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Generate flashcards. Returns JSON string list of {question, answer, timestamp}."""
    global _summarizer
    try:
        _summarizer = Summarizer(provider=provider, api_key=api_key)
        flashcards = _summarizer.generate_flashcards(transcript, title)
        return json.dumps([{"question": fc["front"], "answer": fc["back"], "timestamp": fc.get("timestamp", "")} for fc in flashcards])
    except Exception as e:
        return json.dumps({"error": f"{type(e).__name__}: {e}"})


def generate_notes(transcript: str, title: str, provider: str, api_key: str) -> str:
    """Generate notes. Returns JSON string list of notes."""
    global _notes_generator
    try:
        _notes_generator = NotesGenerator(provider=provider, api_key=api_key)
        notes = _notes_generator.generate_auto_notes(transcript, title)
        return json.dumps({"notes": notes})
    except Exception as e:
        return json.dumps({"error": f"{type(e).__name__}: {e}"})


def fetch_video_metadata(url: str) -> str:
    """Fetch YouTube metadata with yt-dlp (no API key). Returns JSON."""
    try:
        import re as _re
        import yt_dlp
        m = _re.search(r"(?:v=|youtu\.be/|embed/|shorts/|live/|v/)([A-Za-z0-9_-]{11})", url) \
            or _re.match(r"^([A-Za-z0-9_-]{11})$", url.strip())
        if not m:
            return json.dumps({"error": "No YouTube video ID found in that link."})
        vid = m.group(1)
        opts = {"quiet": True, "no_warnings": True, "skip_download": True,
                "noplaylist": True, "socket_timeout": 20}
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info("https://www.youtube.com/watch?v=" + vid, download=False)
        sec = int(info.get("duration") or 0)
        h, rem = divmod(sec, 3600)
        mi, se = divmod(rem, 60)
        dur = f"{h}:{mi:02d}:{se:02d}" if h else f"{mi}:{se:02d}"
        d = info.get("upload_date") or ""
        pub = f"{d[:4]}-{d[4:6]}-{d[6:8]}" if len(d) == 8 else ""
        return json.dumps({"videoId": vid, "title": info.get("title") or "",
            "channel": info.get("channel") or info.get("uploader") or "",
            "thumbnailUrl": info.get("thumbnail") or "", "publishedAt": pub,
            "duration": dur, "durationSec": sec, "tags": info.get("tags") or []})
    except Exception as e:
        return json.dumps({"error": type(e).__name__ + ": " + str(e)})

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
        return json.dumps(_get_settings_store().get(key, default))
    except Exception:
        return json.dumps(default)


def set_setting(key: str, value: str) -> str:
    """Set setting value. Returns JSON string."""
    try:
        _get_settings_store().set(key, value)
        return json.dumps(True)
    except Exception:
        return json.dumps(False)


def answer_question(transcript: str, question: str, title: str, provider: str, api_key: str) -> str:
    """Answer a question from transcript context. Returns a plain string."""
    global _summarizer
    try:
        _summarizer = Summarizer(provider=provider, api_key=api_key)
        return _summarizer.answer_question(transcript, question, title)
    except Exception as e:
        return f"Error: {e}"
