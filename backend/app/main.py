import os

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware


def create_app() -> FastAPI:
    """Create and configure the FastAPI application."""
    application = FastAPI(title="Event Ticket Booking API")

    raw_origins = os.getenv("CORS_ORIGINS", "http://localhost:5173")
    allowed_origins = [origin.strip() for origin in raw_origins.split(",") if origin.strip()]
    application.add_middleware(
        CORSMiddleware,
        allow_origins=allowed_origins,
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    @application.get("/health")
    def health() -> dict[str, str]:
        """Return service liveness status."""
        return {"status": "ok"}

    return application


app = create_app()
