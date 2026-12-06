from fastapi import FastAPI

from risk_engine import __version__, errors
from risk_engine.api import health


def create_app() -> FastAPI:
    # Pas de documentation interactive exposée : le service n'est joignable que par le réseau interne.
    app = FastAPI(
        title="PANOPTES risk-engine", version=__version__, docs_url=None, redoc_url=None, openapi_url=None
    )
    errors.install(app)
    app.include_router(health.router)
    return app
