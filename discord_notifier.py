"""Adaptador para enviar resúmenes de cambios a un webhook de Discord."""

from __future__ import annotations

import json
import urllib.error
import urllib.request

from models import DiffResult, FlagChange, MonitorError

_DISCORD_MAX_CHARS = 1900
_MAX_ITEMS_PER_SECTION = 15


def _format_change(change: FlagChange) -> str:
    if change.kind == "added":
        return f"+ `{change.key}` = `{_truncate(change.new_value or '')}`"
    if change.kind == "removed":
        return f"- `{change.key}` (antes `{_truncate(change.old_value or '')}`)"
    return (
        f"~ `{change.key}`: `{_truncate(change.old_value or '')}`"
        f" -> `{_truncate(change.new_value or '')}`"
    )


def _truncate(text: str, limit: int = 80) -> str:
    cleaned = text.replace("`", "'").replace("\n", " ")
    if len(cleaned) <= limit:
        return cleaned
    return cleaned[: limit - 3] + "..."


def format_discord_message(result: DiffResult) -> str:
    """Construye un mensaje legible respetando el límite de Discord."""
    lines = [
        f"**Cambios en Roblox ({result.source_name})**",
        (
            f"Nuevos: {len(result.added)} | "
            f"Modificados: {len(result.modified)} | "
            f"Eliminados: {len(result.removed)}"
        ),
    ]
    sample = (
        list(result.added[:_MAX_ITEMS_PER_SECTION])
        + list(result.modified[:_MAX_ITEMS_PER_SECTION])
        + list(result.removed[:_MAX_ITEMS_PER_SECTION])
    )
    for change in sample:
        candidate = _format_change(change)
        if sum(len(line) + 1 for line in lines) + len(candidate) > _DISCORD_MAX_CHARS:
            lines.append("... (mensaje recortado por límite de Discord)")
            break
        lines.append(candidate)

    remaining = result.total_changes - len(sample)
    if remaining > 0 and not lines[-1].startswith("..."):
        lines.append(f"... y {remaining} cambio(s) adicional(es).")
    return "\n".join(lines)


class DiscordWebhookNotifier:
    """Envía alertas por HTTP POST a un webhook configurado en variables de entorno."""

    def __init__(self, webhook_url: str, timeout_seconds: float = 10.0) -> None:
        self._webhook_url = webhook_url
        self._timeout_seconds = timeout_seconds

    def notify(self, result: DiffResult) -> None:
        body = json.dumps({"content": format_discord_message(result)}).encode("utf-8")
        req = urllib.request.Request(
            self._webhook_url,
            data=body,
            headers={"Content-Type": "application/json", "User-Agent": "roblox-leak-monitor/1.0"},
            method="POST",
        )
        try:
            with urllib.request.urlopen(req, timeout=self._timeout_seconds) as response:
                status = getattr(response, "status", 204)
                if status < 200 or status >= 300:
                    raise MonitorError(
                        f"Discord rechazó la notificación (HTTP {status}).",
                        context=f"status={status}",
                    )
        except (urllib.error.URLError, TimeoutError, OSError) as exc:
            raise MonitorError(
                f"No se pudo enviar la alerta de '{result.source_name}' a Discord.",
                context=repr(exc),
            ) from exc


class ConsoleNotifier:
    """Notificador local usado cuando no hay webhook de Discord configurado."""

    def notify(self, result: DiffResult) -> None:
        print(format_discord_message(result))
