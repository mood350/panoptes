"""Règle d'architecture : le service Python n'accède jamais directement à PostgreSQL."""

import importlib.util
import pathlib

import pytest

FORBIDDEN = ("psycopg", "psycopg2", "asyncpg", "sqlalchemy", "pg8000")
ROOT = pathlib.Path(__file__).resolve().parents[1]


@pytest.mark.parametrize("module", FORBIDDEN)
def test_no_database_driver_installed(module):
    assert importlib.util.find_spec(module) is None, f"{module} ne doit pas être une dépendance"


def test_no_database_driver_in_requirements_or_code():
    texts = [
        (ROOT / f).read_text(encoding="utf-8").lower() for f in ("requirements.txt", "requirements-dev.txt")
    ]
    texts += [p.read_text(encoding="utf-8").lower() for p in (ROOT / "src").rglob("*.py")]
    for module in FORBIDDEN:
        assert not any(module in t for t in texts), module
