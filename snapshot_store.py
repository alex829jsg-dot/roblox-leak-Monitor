"""Adaptador de almacenamiento local de snapshots en archivos JSON."""

from __future__ import annotations

import json
import re
from pathlib import Path

from models import MonitorError

_SAFE_NAME = re.compile(r"[^a-zA-Z0-9_-]+")


class FileSnapshotStore:
    """Persiste el último estado conocido de cada fuente en un directorio."""

    def __init__(self, base_dir: Path) -> None:
        self._base_dir = base_dir

    def load(self, source_name: str) -> dict[str, str] | None:
        path = self._path_for(source_name)
        if not path.exists():
            return None
        try:
            content = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            raise MonitorError(
                f"No se pudo leer el snapshot local de '{source_name}'.",
                context=repr(exc),
            ) from exc

        if not isinstance(content, dict):
            raise MonitorError(
                f"Formato inválido en snapshot de '{source_name}'.",
                context=f"tipo recibido: {type(content).__name__}",
            )
        return {str(k): str(v) for k, v in content.items()}

    def save(self, source_name: str, data: dict[str, str]) -> None:
        path = self._path_for(source_name)
        try:
            self._base_dir.mkdir(parents=True, exist_ok=True)
            serialized = json.dumps(data, ensure_ascii=False, indent=2, sort_keys=True)
            path.write_text(serialized + "\n", encoding="utf-8")
        except OSError as exc:
            raise MonitorError(
                f"No se pudo guardar el snapshot de '{source_name}'.",
                context=repr(exc),
            ) from exc

    def _path_for(self, source_name: str) -> Path:
        safe = _SAFE_NAME.sub("_", source_name).strip("_") or "source"
        return self._base_dir / f"{safe}.json"
