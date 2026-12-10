"""core package — shared constants and utilities (Android/Chaquopy).

Groq access goes through groq_rest (plain `requests` calls to the
Groq REST API), not the `groq` SDK.
"""

from .groq_rest import DEFAULT_GROQ_MODELS, GROQ_MODELS, get_groq_models, groq_chat

__all__ = ["DEFAULT_GROQ_MODELS", "GROQ_MODELS", "get_groq_models", "groq_chat"]
