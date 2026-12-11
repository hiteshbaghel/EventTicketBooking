import json
import logging
import sys
from typing import Any


def configure_logging(level: int = logging.INFO) -> None:
    """Configure the 'app' logger hierarchy to emit JSON lines to stdout."""
    app_logger = logging.getLogger("app")
    app_logger.setLevel(level)
    if not app_logger.handlers:
        handler = logging.StreamHandler(sys.stdout)
        handler.setFormatter(logging.Formatter("%(message)s"))
        app_logger.addHandler(handler)


def log_event(logger: logging.Logger, **fields: Any) -> None:
    """Emit a structured JSON log record for requests or business events."""
    logger.info(json.dumps(fields, default=str))
