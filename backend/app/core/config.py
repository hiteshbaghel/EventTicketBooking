from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


def parse_cors_origins(raw_origins: str) -> list[str]:
    """Parse comma-separated CORS origins and disallow wildcard '*'."""
    origins = [origin.strip() for origin in raw_origins.split(",") if origin.strip()]
    if "*" in origins:
        raise ValueError("CORS_ORIGINS must not contain wildcard '*'")
    return origins


class CorsSettings(BaseSettings):
    """CORS settings loaded independently so app import never requires DB secrets."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    cors_origins: str = "http://localhost:5173"

    @property
    def cors_origin_list(self) -> list[str]:
        """Return parsed CORS allow-list origins."""
        return parse_cors_origins(self.cors_origins)


class Settings(CorsSettings):
    """Full application configuration loaded from environment variables."""

    database_url: str
    jwt_secret: str


@lru_cache
def get_settings() -> Settings:
    """Return the cached application settings instance."""
    return Settings()
