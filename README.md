# Roblox Leak Monitor (versión plana para subir desde Android)

Todos los archivos están **sueltos en la raíz** (sin carpetas) para que desde Android puedas seleccionarlos todos a la vez y subirlos directo a tu repositorio de GitHub.

## Pasos desde Android

1. Crea un repositorio privado en GitHub (por ejemplo, `roblox-leak-monitor`).
2. Entra a *Add file → Upload files*, selecciona **todos los archivos** del ZIP y súbelos juntos.
3. **Importante para GitHub Actions:** GitHub solo reconoce el archivo `monitor.yml` si está dentro de `.github/workflows/monitor.yml`. Como Android no deja subir carpetas:
   - Abre la pestaña *Actions* en tu repositorio → *set up a workflow yourself*.
   - Cambia el nombre a `monitor.yml`, pega el contenido de `monitor.yml` y guarda el cambio (*Commit changes*).
4. Crea un webhook en un canal privado de tu Discord (*Ajustes del canal → Integraciones → Webhooks*).
5. En tu repositorio ve a *Settings → Secrets and variables → Actions → New repository secret*:
   - Nombre: `DISCORD_WEBHOOK_URL`
   - Valor: la URL del webhook de Discord.
6. (Opcional) En la pestaña *Variables* añade `FILTER_KEYWORDS` (ej. `ban,appeal,secondchance`). Si lo omites, avisa de cualquier cambio.
7. En *Actions → Roblox Leak Monitor → Run workflow* haz la primera ejecución.

## Pruebas locales

```bash
python3 -m unittest discover -p "test_*.py" -v
```
