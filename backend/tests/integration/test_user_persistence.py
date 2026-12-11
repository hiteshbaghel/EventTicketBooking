import os
import uuid
from datetime import datetime, timezone
from pathlib import Path

from alembic import command
from alembic.config import Config
from sqlalchemy import select

from app.core.db import get_engine, get_session_factory
from app.domain.enums import UserRole
from app.domain.models import User

DATABASE_URL = os.getenv(
    "DATABASE_URL",
    "postgresql+psycopg://postgres:devpassword@localhost:5432/event_booking",
)


def _upgrade_db(database_url: str) -> None:
    alembic_ini = Path(__file__).resolve().parents[2] / "alembic.ini"
    cfg = Config(str(alembic_ini))
    cfg.set_main_option("sqlalchemy.url", database_url)
    command.upgrade(cfg, "head")


def test_saved_user_can_be_read_back() -> None:
    _upgrade_db(DATABASE_URL)
    engine = get_engine(DATABASE_URL)
    session_factory = get_session_factory(engine)
    user_id = uuid.uuid4()
    created_at = datetime.now(timezone.utc)

    with session_factory() as session:
        user = User(
            id=user_id,
            name="Alice",
            email=f"alice-{user_id}@example.com",
            password_hash="hashed-password",
            role=UserRole.USER,
            created_at=created_at,
        )
        session.add(user)
        session.commit()

    try:
        with session_factory() as session:
            loaded = session.scalar(select(User).where(User.id == user_id))

        assert loaded is not None
        assert loaded.id == user_id
        assert loaded.name == "Alice"
        assert loaded.email == f"alice-{user_id}@example.com"
        assert loaded.password_hash == "hashed-password"
        assert loaded.role == UserRole.USER
        assert loaded.created_at == created_at
    finally:
        with session_factory() as session:
            existing = session.scalar(select(User).where(User.id == user_id))
            if existing is not None:
                session.delete(existing)
                session.commit()
        engine.dispose()
