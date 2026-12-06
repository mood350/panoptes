import uvicorn

from risk_engine.config import Settings
from risk_engine.logging import configure
from risk_engine.main import create_app


def main() -> None:
    settings = Settings()
    configure(settings.log_level)
    uvicorn.run(create_app(), host=settings.host, port=settings.port, log_config=None, server_header=False)


if __name__ == "__main__":
    main()
