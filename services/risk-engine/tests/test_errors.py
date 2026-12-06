from fastapi import Body
from fastapi.testclient import TestClient

from risk_engine.main import create_app


def make_client() -> TestClient:
    app = create_app()

    @app.post("/echo")
    def echo(amount: int = Body(embed=True, gt=0)) -> dict[str, int]:
        return {"amount": amount}

    @app.get("/boom")
    def boom() -> None:
        raise RuntimeError("secret-db-host:5432 password=xyz")

    return TestClient(app, raise_server_exceptions=False)


def test_unknown_route_is_problem_404():
    r = make_client().get("/nope", headers={"X-Correlation-Id": "corr-1"})
    assert r.status_code == 404
    assert r.headers["content-type"] == "application/problem+json"
    assert r.json()["code"] == "NOT_FOUND"
    assert r.json()["correlation_id"] == "corr-1"


def test_wrong_method_is_405_with_its_own_code():
    r = make_client().get("/echo")
    assert r.status_code == 405
    assert r.json()["code"] == "METHOD_NOT_ALLOWED"
    assert r.headers["allow"] == "POST"


def test_validation_error_is_422_with_pointer():
    r = make_client().post("/echo", json={"amount": -1})
    assert r.status_code == 422
    body = r.json()
    assert body["code"] == "VALIDATION_FAILED"
    assert body["errors"][0]["pointer"] == "/amount"


def test_unexpected_error_does_not_leak():
    r = make_client().get("/boom")
    assert r.status_code == 500
    assert r.json()["code"] == "INTERNAL_ERROR"
    assert "secret-db-host" not in r.text
    assert "RuntimeError" not in r.text
