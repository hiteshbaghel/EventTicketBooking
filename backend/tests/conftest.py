import os
from collections.abc import Iterator
from pathlib import Path

import pytest
from alembic import command
from alembic.config import Config
from sqlalchemy import Engine, text
from sqlalchemy.orm import Session, sessionmaker

from app.core.db import Base, get_engine, get_session_factory

DEFAULT_TEST_DATABASE_URL = (
    "postgresql+psycopg://postgres:devpassword@localhost:5433/event_booking"
)


def _run_migrations(database_url: str) -> None:
    alembic_ini = Path(__file__).resolve().parents[1] / "alembic.ini"
    cfg = Config(str(alembic_ini))
    cfg.set_main_option("sqlalchemy.url", database_url)
    command.upgrade(cfg, "head")


@pytest.fixture(scope="session")
def db_engine() -> Iterator[Engine]:
    """Provide a migrated PostgreSQL engine for integration tests."""
    database_url = os.getenv("DATABASE_URL", DEFAULT_TEST_DATABASE_URL)
    _run_migrations(database_url)
    engine = get_engine(database_url)
    try:
        yield engine
    finally:
        engine.dispose()


@pytest.fixture(scope="session")
def session_factory(db_engine: Engine) -> sessionmaker[Session]:
    """Provide a SQLAlchemy session factory bound to the migrated engine."""
    return get_session_factory(db_engine)


@pytest.fixture()
def db_session(
    db_engine: Engine,
    session_factory: sessionmaker[Session],
) -> Iterator[Session]:
    """Yield a session and truncate all tables after each test for isolation."""
    with session_factory() as session:
        yield session

    table_names = ", ".join(
        f'"{table.name}"' for table in reversed(Base.metadata.sorted_tables)
    )
    if table_names:
        with db_engine.begin() as conn:
            conn.execute(text(f"TRUNCATE TABLE {table_names} RESTART IDENTITY CASCADE"))
