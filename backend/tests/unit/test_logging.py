import json
import logging

import pytest
from fastapi.testclient import TestClient

from app.main import create_app


def test_request_is_logged_with_id_and_status_without_secrets(
    caplog: pytest.LogCaptureFixture,
) -> None:
    client = TestClient(create_app())

    with caplog.at_level(logging.INFO, logger="app.requests"):
        response = client.get(
            "/health?token=secret-query-token",
            headers={"Authorization": "Bearer secret-jwt-token"},
        )

    assert response.status_code == 200
    request_id = response.headers.get("x-request-id")
    assert request_id

    entries = [
        json.loads(record.getMessage())
        for record in caplog.records
        if record.name == "app.requests"
    ]
    assert len(entries) == 1
    entry = entries[0]
    assert entry["request_id"] == request_id
    assert entry["method"] == "GET"
    assert entry["path"] == "/health"
    assert entry["status"] == 200
    assert isinstance(entry["duration_ms"], (int, float))
    assert "secret-jwt-token" not in caplog.text
    assert "secret-query-token" not in caplog.text
