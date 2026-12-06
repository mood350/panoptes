import pytest
from pydantic import ValidationError

from risk_engine.config import Settings


def test_defaults_listen_on_loopback(monkeypatch):
    monkeypatch.delenv("RISK_ENGINE_HOST", raising=False)
    assert Settings().host == "127.0.0.1"


def test_invalid_port_is_rejected(monkeypatch):
    monkeypatch.setenv("RISK_ENGINE_PORT", "70000")
    with pytest.raises(ValidationError):
        Settings()
