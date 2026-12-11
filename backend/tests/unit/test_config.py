import pytest

from app.core.config import Settings


def test_settings_read_database_url_and_jwt_secret_from_env(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    monkeypatch.setenv(
        "DATABASE_URL",
        "postgresql+psycopg://postgres:test@localhost:5432/EventTicketBooking",
    )
    monkeypatch.setenv("JWT_SECRET", "test-jwt-secret")

    settings = Settings()

    assert settings.database_url == "postgresql+psycopg://postgres:test@localhost:5432/EventTicketBooking"
    assert settings.jwt_secret == "test-jwt-secret"
