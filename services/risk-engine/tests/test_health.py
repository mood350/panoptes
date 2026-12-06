from fastapi.testclient import TestClient

from risk_engine.main import create_app

client = TestClient(create_app())


def test_live_and_ready_are_up():
    assert client.get("/health/live").json() == {"status": "UP"}
    assert client.get("/health/ready").json() == {"status": "UP"}


def test_interactive_docs_are_not_exposed():
    for path in ("/docs", "/redoc", "/openapi.json"):
        assert client.get(path).status_code == 404
