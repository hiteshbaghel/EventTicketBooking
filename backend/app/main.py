from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.core.config import CorsSettings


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

    @application.get("/health")
    def health() -> dict[str, str]:
        """Return service liveness status."""
        return {"status": "ok"}

    return application


app = create_app()
