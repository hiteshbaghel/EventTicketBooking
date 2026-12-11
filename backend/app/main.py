import json
import logging
import time
import uuid

from fastapi import FastAPI, Request, Response
from fastapi.middleware.cors import CORSMiddleware

from app.core.config import CorsSettings

request_logger = logging.getLogger("app.requests")


def create_app(settings: CorsSettings | None = None) -> FastAPI:
    """Create and configure the FastAPI application."""
    application = FastAPI(title="Event Ticket Booking API")
    cors_settings = settings or CorsSettings()

    application.add_middleware(
        CORSMiddleware,
        allow_origins=cors_settings.cors_origin_list,
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    @application.middleware("http")
    async def log_requests(request: Request, call_next) -> Response:
        """Assign a request ID and log method, path, status, and duration without secrets."""
        request_id = str(uuid.uuid4())
        start = time.perf_counter()
        response = await call_next(request)
        duration_ms = round((time.perf_counter() - start) * 1000, 2)
        response.headers["X-Request-ID"] = request_id
        request_logger.info(
            json.dumps(
                {
                    "request_id": request_id,
                    "method": request.method,
                    "path": request.url.path,
                    "status": response.status_code,
                    "duration_ms": duration_ms,
                }
            )
        )
        return response

    @application.get("/health")
    def health() -> dict[str, str]:
        """Return service liveness status."""
        return {"status": "ok"}

    return application


app = create_app()
