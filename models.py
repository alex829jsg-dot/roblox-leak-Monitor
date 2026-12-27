"""Modelos de dominio y contratos (puertos) del monitor de filtraciones."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Protocol


class MonitorError(Exception):
    """Error base controlado para fallos externos o de validación."""

    def __init__(self, message: str, *, context: str = "") -> None:
        super().__init__(message)
        self.context = context


@dataclass(frozen=True)
class SourceConfig:
    """Configuración inmutable de una fuente pública a monitorear."""

    name: str
    url: str
    timeout_seconds: float = 15.0
    max_retries: int = 2


@dataclass(frozen=True)
class FlagChange:
    """Cambio detectado en una clave específica de configuración."""

    key: str
    kind: str  # "added" | "removed" | "modified"
    old_value: str | None
    new_value: str | None


@dataclass(frozen=True)
class DiffResult:
    """Resumen de diferencias entre dos snapshots de una misma fuente."""

    source_name: str
    is_baseline: bool
    added: tuple[FlagChange, ...] = ()
    removed: tuple[FlagChange, ...] = ()
    modified: tuple[FlagChange, ...] = ()

    @property
    def has_changes(self) -> bool:
        return bool(self.added or self.removed or self.modified)

    @property
    def total_changes(self) -> int:
        return len(self.added) + len(self.removed) + len(self.modified)


@dataclass(frozen=True)
class RunSummary:
    """Resultado agregado de una ejecución completa del monitor."""

    results: tuple[DiffResult, ...]
    failures: tuple[str, ...]


class SettingsFetcher(Protocol):
    """Puerto para obtener el diccionario de claves de una fuente remota."""

    def fetch(self, source: SourceConfig) -> dict[str, str]:
        ...


class SnapshotStore(Protocol):
    """Puerto para leer y guardar el último snapshot conocido por fuente."""

    def load(self, source_name: str) -> dict[str, str] | None:
        ...

    def save(self, source_name: str, data: dict[str, str]) -> None:
        ...


class Notifier(Protocol):
    """Puerto para enviar alertas cuando se detectan cambios."""

    def notify(self, result: DiffResult) -> None:
        ...
