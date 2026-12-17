# Frontend — Sistema de renta de vehículos

Aplicación Angular (standalone, sin SSR) que consume el backend Spring Boot.

## Requisitos

- Node.js 20+ (probado con Node 24)
- Backend corriendo en `http://localhost:8080`

## Ejecutar

```bash
npm install
npm start
```

La aplicación queda en `http://localhost:4200`.

Usuario de prueba: `empleado` / `Empleado123!`

## Configuración

La URL de la API se define en `src/environments/environment.ts`
(`apiBaseUrl`, por defecto `http://localhost:8080/api`).

## Estructura

- `src/app/core/` — modelos, servicio de autenticación (JWT en
  `localStorage`), interceptor que agrega `Authorization: Bearer` y
  redirige al login ante un 401, guard de rutas y servicio de API.
- `src/app/layout/` — navegación lateral y cierre de sesión.
- `src/app/pages/` — login, resumen, clientes, categorías, vehículos,
  rentas (nueva renta con total estimado, devolución y cancelación)
  y reportes por periodo.

## Compilar

```bash
npm run build
```
