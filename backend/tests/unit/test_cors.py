import pytest
from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.main import create_app


def test_allowed_origin_gets_cors_header_and_unknown_origin_does_not(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    monkeypatch.setenv("DATABASE_URL", "postgresql+psycopg://postgres:test@localhost:5432/test")
    monkeypatch.setenv("JWT_SECRET", "test-secret")
    monkeypatch.setenv("CORS_ORIGINS", "http://localhost:5173, https://events.hiteshbaghel.in")
    get_settings.cache_clear()

    try:
        client = TestClient(create_app())

        allowed_local = client.get("/health", headers={"Origin": "http://localhost:5173"})
        allowed_prod = client.get("/health", headers={"Origin": "https://events.hiteshbaghel.in"})
        unknown = client.get("/health", headers={"Origin": "https://evil.example.com"})

        assert allowed_local.status_code == 200
        assert allowed_local.headers.get("access-control-allow-origin") == "http://localhost:5173"
        assert allowed_prod.headers.get("access-control-allow-origin") == "https://events.hiteshbaghel.in"
        assert "access-control-allow-origin" not in unknown.headers
    finally:
        get_settings.cache_clear()
