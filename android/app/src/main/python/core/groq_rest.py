"""
Groq REST API client using plain requests — no groq SDK dependency.
Calls https://api.groq.com/openai/v1/chat/completions
"""

import os
import logging
from typing import Optional

logger = logging.getLogger(__name__)

# Default models in cascade order (same as original)
DEFAULT_GROQ_MODELS: list[str] = [
    "llama-3.3-70b-versatile",
    "meta-llama/llama-4-scout-17b-16e-instruct",
    "llama-3.1-8b-instant",
]

GROQ_MODELS = DEFAULT_GROQ_MODELS


def get_groq_models() -> list[str]:
    env_val = os.getenv("GROQ_MODELS", "").strip()
    if env_val:
        return [m.strip() for m in env_val.split(",") if m.strip()]
    return DEFAULT_GROQ_MODELS


def groq_chat(messages: list, max_tokens: int, api_key: Optional[str] = None) -> str:
    """
    Call Groq REST API with model cascade.
    Tries models in order, skipping to next on 429 / rate_limit / model_decommissioned.
    """
    import requests

    key = api_key or os.getenv("GROQ_API_KEY")
    if not key:
        raise RuntimeError("GROQ_API_KEY not set")

    url = "https://api.groq.com/openai/v1/chat/completions"
    headers = {
        "Authorization": f"Bearer {key}",
        "Content-Type": "application/json",
    }

    models = get_groq_models()
    last_err: Exception = RuntimeError("No Groq models available.")

    for i, model in enumerate(models):
        payload = {
            "model": model,
            "messages": messages,
            "max_tokens": max_tokens,
            "temperature": 0.3,
        }
        try:
            r = requests.post(url, headers=headers, json=payload, timeout=60)
            if r.status_code == 429:
                logger.warning("Groq: model %r rate limited (429), trying next...", model)
                continue
            r.raise_for_status()
            data = r.json()
            content = data["choices"][0]["message"]["content"]
            if not content or not content.strip():
                logger.warning(
                    "Groq: model %r returned empty string (possible content filter), trying next...",
                    model,
                )
                last_err = RuntimeError(f"Model {model!r} returned an empty response.")
                continue
            if i > 0:
                logger.warning(
                    "Groq: using fallback model %r (preferred model(s) unavailable)", model
                )
            return content
        except requests.HTTPError as exc:
            last_err = exc
            exc_str = str(exc).lower()
            if "429" in str(exc) or "rate_limit" in exc_str or "model_decommissioned" in exc_str:
                logger.warning("Groq: model %r skipped (%s), trying next...", model, exc)
                continue
            raise
        except Exception as exc:
            last_err = exc
            if "429" in str(exc) or "rate_limit" in str(exc).lower() or "model_decommissioned" in str(exc).lower():
                logger.warning("Groq: model %r skipped (%s), trying next...", model, exc)
                continue
            raise

    raise last_err
