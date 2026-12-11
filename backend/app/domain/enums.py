from enum import StrEnum


class UserRole(StrEnum):
    """Supported user roles for authorization."""

    USER = "user"
    ADMIN = "admin"
