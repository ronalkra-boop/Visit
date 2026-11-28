# Visits 2.0 — Gestión de Iglesia y Cuidado Pastoral

Aplicación web y móvil para gestión de servicios, conteos rápidos, pase de lista nominal, recepción de nuevas visitas, directorio de miembros, análisis de crecimiento y cuidado pastoral.

## Características principales
- **Sincronización en tiempo real con Firebase Firestore** (`visits`, `members`, `attendance`, `users`), compatible 100 % con la aplicación móvil Android.
- **Modo Vista App Móvil / Pantalla Completa** para desarrollo y revisión visual rápida desde **Google AI Studio** o cualquier navegador.
- **Seguridad:** Contraseñas cifradas con `PBKDF2-HMAC-SHA256` compatibles entre Web y Android.
- **Reportes Oficiales:** Exportación a PDF multipágina con membrete institucional y hojas de cálculo Excel (`.csv` con UTF-8 BOM), además de respaldo/restauración en `.json`.

## Ejecución local
```bash
npm install
npm run dev
```
