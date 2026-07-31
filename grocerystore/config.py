import os
from dataclasses import dataclass, field


def _env_bool(name: str, default: bool) -> bool:
    value = os.getenv(name)
    if value is None:
        return default
    return value.strip().lower() in {"1", "true", "yes", "on"}


def _default_base_dir() -> str:
    return os.getenv("GROCERY_BASE_DIR", os.getcwd())


@dataclass(frozen=True)
class Config:
    base_dir: str = field(default_factory=_default_base_dir)
    data_dir: str = field(init=False)
    reports_dir: str = field(init=False)
    backups_dir: str = field(init=False)
    workbook_path: str = field(init=False)
    store_name: str = field(default_factory=lambda: os.getenv("GROCERY_STORE_NAME", "Gina's Sari-Sari Store"))
    default_threshold: int = field(default_factory=lambda: int(os.getenv("GROCERY_DEFAULT_THRESHOLD", "10")))
    secret_key: str = field(default_factory=lambda: os.getenv("GROCERY_SECRET_KEY", "replace-this-in-production"))
    debug: bool = field(default_factory=lambda: _env_bool("GROCERY_DEBUG", True))
    host: str = field(default_factory=lambda: os.getenv("GROCERY_HOST", "127.0.0.1"))
    port: int = field(default_factory=lambda: int(os.getenv("GROCERY_PORT", "5000")))

    def __post_init__(self):
        data_dir = os.getenv("GROCERY_DATA_DIR", os.path.join(self.base_dir, "data"))
        reports_dir = os.getenv("GROCERY_REPORTS_DIR", os.path.join(self.base_dir, "reports"))
        backups_dir = os.getenv("GROCERY_BACKUPS_DIR", os.path.join(self.base_dir, "backups"))
        workbook_name = os.getenv("GROCERY_WORKBOOK_NAME", "store_data.xlsx")
        workbook_path = os.getenv("GROCERY_WORKBOOK_PATH", os.path.join(data_dir, workbook_name))

        object.__setattr__(self, "data_dir", data_dir)
        object.__setattr__(self, "reports_dir", reports_dir)
        object.__setattr__(self, "backups_dir", backups_dir)
        object.__setattr__(self, "workbook_path", workbook_path)


CONFIG = Config()
