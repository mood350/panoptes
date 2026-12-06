from fastapi import APIRouter

router = APIRouter(prefix="/health", tags=["santé"])


@router.get("/live")
def live() -> dict[str, str]:
    return {"status": "UP"}


@router.get("/ready")
def ready() -> dict[str, str]:
    # Aucune dépendance externe pour l'instant : prêt dès que le processus répond.
    return {"status": "UP"}
