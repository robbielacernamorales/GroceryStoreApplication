import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Config:
    base_dir: str = "h:/grocerystore"
    data_dir: str = os.path.join(base_dir, "data")
    reports_dir: str = os.path.join(base_dir, "reports")
    backups_dir: str = os.path.join(base_dir, "backups")
    workbook_path: str = os.path.join(data_dir, "yong_sheng_store_data.xlsx")
    store_name: str = "Gina's Sari-Sari Store"
    default_threshold: int = 10
    secret_key: str = "replace-this-in-production"


CONFIG = Config()
