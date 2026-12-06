import logging
import uuid

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException

log = logging.getLogger(__name__)
TYPE_BASE = "https://docs.panoptes.example/errors/"
_CODES = {
    404: "NOT_FOUND",
    405: "METHOD_NOT_ALLOWED",
    415: "UNSUPPORTED_MEDIA_TYPE",
    503: "SERVICE_UNAVAILABLE",
}


def _problem(request: Request, status: int, code: str, title: str, **extra: object) -> JSONResponse:
    body = {
        "type": TYPE_BASE + code.lower().replace("_", "-"),
        "title": title,
        "status": status,
        "code": code,
        "correlation_id": request.headers.get("x-correlation-id") or f"corr-{uuid.uuid4()}",
        **extra,
    }
    return JSONResponse(body, status_code=status, media_type="application/problem+json")


def install(app: FastAPI) -> None:
    """Même format Problem Details que l'application principale ; aucun détail technique renvoyé."""

    @app.exception_handler(HTTPException)
    async def http_error(request: Request, exc: HTTPException) -> JSONResponse:
        # shortcut: autres 4xx sans code dédié dans le contrat -> MALFORMED_REQUEST ; à compléter avec PAN-012
        code = _CODES.get(
            exc.status_code, "INTERNAL_ERROR" if exc.status_code >= 500 else "MALFORMED_REQUEST"
        )
        response = _problem(request, exc.status_code, code, "Erreur de requête")
        if exc.headers:  # conserve par exemple l'en-tête Allow d'une réponse 405
            response.headers.update(exc.headers)
        return response

    @app.exception_handler(RequestValidationError)
    async def validation_error(request: Request, exc: RequestValidationError) -> JSONResponse:
        errors = [
            {
                "pointer": "/" + "/".join(str(p) for p in e["loc"][1:]),
                "code": str(e["type"]).upper(),
                "message": e["msg"],
            }
            for e in exc.errors()
        ]
        return _problem(
            request, 422, "VALIDATION_FAILED", "La requête ne respecte pas le contrat", errors=errors
        )

    @app.exception_handler(Exception)
    async def unexpected(request: Request, exc: Exception) -> JSONResponse:
        log.exception("Erreur interne inattendue")
        return _problem(request, 500, "INTERNAL_ERROR", "Erreur interne")
