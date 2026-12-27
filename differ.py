"""Lógica pura de comparación de snapshots (sin E/S ni dependencias externas)."""

from __future__ import annotations

from models import DiffResult, FlagChange


def compute_diff(
    source_name: str,
    previous: dict[str, str] | None,
    current: dict[str, str],
) -> DiffResult:
    """Calcula claves agregadas, eliminadas y modificadas entre dos estados."""
    if previous is None:
        return DiffResult(source_name=source_name, is_baseline=True)

    prev_keys = set(previous.keys())
    curr_keys = set(current.keys())

    added = tuple(
        FlagChange(key=k, kind="added", old_value=None, new_value=current[k])
        for k in sorted(curr_keys - prev_keys)
    )
    removed = tuple(
        FlagChange(key=k, kind="removed", old_value=previous[k], new_value=None)
        for k in sorted(prev_keys - curr_keys)
    )
    modified = tuple(
        FlagChange(key=k, kind="modified", old_value=previous[k], new_value=current[k])
        for k in sorted(prev_keys & curr_keys)
        if previous[k] != current[k]
    )

    return DiffResult(
        source_name=source_name,
        is_baseline=False,
        added=added,
        removed=removed,
        modified=modified,
    )


def filter_by_keywords(result: DiffResult, keywords: tuple[str, ...]) -> DiffResult:
    """Filtra cambios cuyo nombre o valor contenga alguna palabra clave."""
    if not keywords:
        return result

    normalized = tuple(k.lower() for k in keywords if k.strip())
    if not normalized:
        return result

    def matches(change: FlagChange) -> bool:
        haystack = " ".join(
            [change.key, change.old_value or "", change.new_value or ""]
        ).lower()
        return any(word in haystack for word in normalized)

    return DiffResult(
        source_name=result.source_name,
        is_baseline=result.is_baseline,
        added=tuple(c for c in result.added if matches(c)),
        removed=tuple(c for c in result.removed if matches(c)),
        modified=tuple(c for c in result.modified if matches(c)),
    )
