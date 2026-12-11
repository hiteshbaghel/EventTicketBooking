import uuid
from datetime import datetime, timezone

from sqlalchemy import select
from sqlalchemy.orm import Session, sessionmaker

from app.domain.enums import UserRole
from app.domain.models import User


def test_saved_user_can_be_read_back(
    db_session: Session,
    session_factory: sessionmaker[Session],
) -> None:
    user_id = uuid.uuid4()
    created_at = datetime.now(timezone.utc)

    db_session.add(
        User(
            id=user_id,
            name="Alice",
            email=f"alice-{user_id}@example.com",
            password_hash="hashed-password",
            role=UserRole.USER,
            created_at=created_at,
        )
    )
    db_session.commit()

    with session_factory() as read_session:
        loaded = read_session.scalar(select(User).where(User.id == user_id))

    assert loaded is not None
    assert loaded.id == user_id
    assert loaded.name == "Alice"
    assert loaded.email == f"alice-{user_id}@example.com"
    assert loaded.password_hash == "hashed-password"
    assert loaded.role == UserRole.USER
    assert loaded.created_at == created_at
