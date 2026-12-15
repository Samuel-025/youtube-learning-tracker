"""Transcript extraction: yt-dlp primary, youtube-transcript-api fallback."""

import os
import re
import shutil
import tempfile
from pathlib import Path
from typing import Any, Optional

# yt-dlp (primary)
try:
    import yt_dlp  # type: ignore[import-untyped]
    _YTDLP_AVAILABLE = True
except ImportError:
    _YTDLP_AVAILABLE = False

# youtube-transcript-api (fallback)
try:
    from youtube_transcript_api import YouTubeTranscriptApi  # type: ignore[import-untyped]
    _YT_AVAILABLE = True
except ImportError:
    _YT_AVAILABLE = False

# Strip VTT markup tags like <00:00:01.000>, <c>, </c>
_VTT_TAG_RE    = re.compile(r"<[^>]+>")
_TIMESTAMP_LINE = re.compile(
    r"^\d{2}:\d{2}:\d{2}\.\d{3}\s+-->\s+\d{2}:\d{2}:\d{2}\.\d{3}"
)


class TranscriptExtractor:
    DEFAULT_LANGUAGES: list[str] = ["en", "en-US", "en-GB", "hi"]

    def __init__(self, preferred_languages: Optional[list[str]] = None):
        self.preferred_languages: list[str] = (
            preferred_languages or self.DEFAULT_LANGUAGES
        )

    # ------------------------------------------------------------------ #
    #  Public API                                                          #
    # ------------------------------------------------------------------ #

    def extract(self, video_id: str) -> tuple[str, str]:
        """
        Auto-extract transcript for *video_id*.
        Returns (transcript_text, source_label).
        Tries yt-dlp first, falls back to youtube-transcript-api.
        """
        # 1. youtube-transcript-api (one fast request)
        if _YT_AVAILABLE:
            text, src = self._extract_yt_api(video_id)
            if text:
                return text, src

        # 2. yt-dlp fallback (single attempt, short timeouts)
        if _YTDLP_AVAILABLE:
            text, src = self._extract_ytdlp(video_id)
            if text:
                return text, src

        return "", "unavailable"

    def from_text(self, text: str) -> tuple[str, str]:
        """Accept manually pasted transcript text."""
        return text.strip(), "manual"

    def from_file(self, filepath: str) -> tuple[str, str]:
        """Accept transcript from uploaded .txt file."""
        with open(filepath, "r", encoding="utf-8") as f:
            content = f.read().strip()
        return content, "upload"

    # ------------------------------------------------------------------ #
    #  yt-dlp extractor                                                    #
    # ------------------------------------------------------------------ #

    def _extract_ytdlp(self, video_id: str) -> tuple[str, str]:
        """Download subtitles via yt-dlp and parse into timestamped text."""
        url = f"https://www.youtube.com/watch?v={video_id}"

        # fix #12: ignore_cleanup_errors avoids PermissionError on Windows when
        # yt-dlp background threads haven't released file handles yet.
        with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmpdir:
            for sub_type, _ydl_key in [("manual", "subtitles"), ("auto", "automatic_captions")]:
                vtt_path = self._download_vtt(url, tmpdir, sub_type)
                if vtt_path:
                    text = self._parse_vtt(vtt_path)
                    if text:
                        return text, f"yt-dlp ({sub_type} subs)"

        return "", ""

    def _download_vtt(self, url: str, outdir: str, sub_type: str) -> Optional[Path]:
        """Use yt-dlp to download the best available subtitle file to outdir."""
        # fix #6: deduplicate lang_codes so "en" is not listed twice when
        # preferred_languages already contains it.
        seen: set[str] = set()
        lang_codes: list[str] = []
        for lang in self.preferred_languages + ["en"]:
            if lang not in seen:
                seen.add(lang)
                lang_codes.append(lang)

        class _NullLogger:
            def debug(self, msg: str) -> None:
                pass
            def warning(self, msg: str) -> None:
                pass
            def error(self, msg: str) -> None:
                pass

        base_opts: dict[str, Any] = {
            "skip_download": True,
            "quiet": True,
            "no_warnings": True,
            "logger": _NullLogger(),
            "outtmpl": os.path.join(outdir, "%(id)s.%(ext)s"),
            "subtitlesformat": "vtt",
            "socket_timeout": 15,
            "retries": 1,
            "extractor_retries": 1,
            "fragment_retries": 1,
            # fix: player_client bypass avoids 429 HTTP rate limits and JS challenge solvers
            "extractor_args": {
                "youtube": {
                    "player_client": ["web", "android"],
                }
            },
        }

        # fix: pass ffmpeg_location so yt-dlp can find ffmpeg on Windows
        ff_path = shutil.which("ffmpeg")
        if ff_path:
            base_opts["ffmpeg_location"] = str(Path(ff_path).parent)

        if sub_type == "manual":
            base_opts["writesubtitles"] = True
        else:
            base_opts["writeautomaticsub"] = True

        # fix: try combined language list first, then individual languages
        # to prevent a 429 rate limit on a single language track (e.g. 'hi')
        # from breaking subtitle extraction for primary languages.
        attempts = [lang_codes]
        for langs in attempts:
            ydl_opts = dict(base_opts)
            ydl_opts["subtitleslangs"] = langs
            try:
                with yt_dlp.YoutubeDL(ydl_opts) as ydl:  # type: ignore[arg-type]
                    ydl.download([url])
            except Exception:
                pass

            for f in Path(outdir).glob("*.vtt"):
                return f
        return None

    def _parse_vtt(self, vtt_path: Path) -> str:
        """Parse a VTT subtitle file into clean [MM:SS] timestamped lines."""
        raw = vtt_path.read_text(encoding="utf-8", errors="ignore")
        lines = raw.splitlines()

        segments: list[tuple[float, str]] = []
        current_start: Optional[float] = None
        current_text: list[str] = []

        for line in lines:
            line = line.strip()

            if _TIMESTAMP_LINE.match(line):
                if current_start is not None and current_text:
                    txt = " ".join(current_text).strip()
                    if txt:
                        segments.append((current_start, txt))
                start_str = line.split("-->")[0].strip()
                current_start = self._vtt_time_to_seconds(start_str)
                current_text = []

            elif line and not line.startswith("WEBVTT") and not line.isdigit() and "-->" not in line:
                clean = _VTT_TAG_RE.sub("", line).strip()
                if clean and clean not in current_text:
                    current_text.append(clean)

        if current_start is not None and current_text:
            txt = " ".join(current_text).strip()
            if txt:
                segments.append((current_start, txt))

        deduped: list[tuple[float, str]] = []
        prev = ""
        for start, txt in segments:
            if txt != prev:
                deduped.append((start, txt))
                prev = txt

        parts: list[str] = []
        for start, txt in deduped:
            total_sec = int(start)
            hours, rem = divmod(total_sec, 3600)
            mins, secs = divmod(rem, 60)
            ts = f"[{hours}:{mins:02d}:{secs:02d}]" if hours else f"[{mins:02d}:{secs:02d}]"
            parts.append(f"{ts} {txt}")

        return "\n".join(parts)

    @staticmethod
    def _vtt_time_to_seconds(ts: str) -> float:
        """Convert VTT timestamp HH:MM:SS.mmm to total seconds."""
        try:
            ts = ts.split(".")[0]
            parts = ts.split(":")
            if len(parts) == 3:
                h, m, s = parts
                return int(h) * 3600 + int(m) * 60 + int(s)
            elif len(parts) == 2:
                m, s = parts
                return int(m) * 60 + int(s)
        except Exception:
            pass
        return 0.0

    # ------------------------------------------------------------------ #
    #  youtube-transcript-api fallback                                     #
    # ------------------------------------------------------------------ #

    def _extract_yt_api(self, video_id: str) -> tuple[str, str]:
        """Fallback: extract via youtube-transcript-api.

        fix #6: use full preferred_languages list (not a subset) so the
        fallback covers the same languages as the yt-dlp path.
        """
        try:
            ytt_api = YouTubeTranscriptApi()
            transcript_list = ytt_api.list(video_id)

            try:
                transcript = transcript_list.find_transcript(self.preferred_languages)
            except Exception:
                available = list(transcript_list)
                if not available:
                    return "", "unavailable"
                transcript = available[0]
                try:
                    transcript = transcript.translate("en")
                except Exception:
                    pass

            entries = transcript.fetch()
            parts: list[str] = []
            for entry in entries:
                if isinstance(entry, dict):
                    start = entry.get("start", 0)
                    txt   = entry.get("text", "").replace("\n", " ").strip()
                else:
                    start = float(getattr(entry, "start", 0))
                    txt   = str(getattr(entry, "text", "")).replace("\n", " ").strip()
                if not txt:
                    continue
                total_sec = int(start)
                hours, rem = divmod(total_sec, 3600)
                mins, secs = divmod(rem, 60)
                ts = f"[{hours}:{mins:02d}:{secs:02d}]" if hours else f"[{mins:02d}:{secs:02d}]"
                parts.append(f"{ts} {txt}")

            return "\n".join(parts).strip(), "youtube-transcript-api"
        except Exception:
            return "", "unavailable"
