# Sistema de Renta de Vehículos

Aplicación web para operar una agencia de renta de vehículos. El
empleado inicia sesión y desde ahí gestiona clientes, categorías,
vehículos, rentas y devoluciones, y consulta reportes de ingresos y
disponibilidad.

## Herramientas

| Componente | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Maven 3.9 |
| Seguridad | Spring Security, JWT HS256 |
| Persistencia | Spring Data JPA, PostgreSQL 17 |
| Frontend | Angular 22, TypeScript, CSS propio |
| Base de datos | PostgreSQL 17 en Docker Compose |
| Pruebas | JUnit 5 y Mockito, 27 pruebas unitarias |

Requisitos: Docker con Compose, JDK 21, Maven 3.9+ y Node.js 20.19+,
22.12+ o 24+ con npm.

## Estructura

```text
backend/            API REST (Spring Boot)
frontend/           Aplicación Angular
database/           01_ddl.sql (esquema) y 02_dml.sql (datos iniciales)
docs/               Análisis, diagramas y documentación técnica
docker-compose.yml  PostgreSQL 17
```

## Ejecución

1. Base de datos:

```bash
docker compose up -d
```

PostgreSQL queda en el puerto 5432. Al crear el volumen por primera
vez se ejecutan `01_ddl.sql` y `02_dml.sql`: se crea el esquema y se
cargan los datos iniciales (1 empleado, 3 categorías, 4 clientes,
6 vehículos y 3 rentas). Valores por defecto: base `vehicle_rental`,
usuario `rental_user`, contraseña `rental_password`. Se pueden cambiar
con variables de entorno (`POSTGRES_DB`, `POSTGRES_USER`,
`POSTGRES_PASSWORD`, `POSTGRES_PORT`).

2. Backend:

```bash
cd backend
mvn test
mvn spring-boot:run
```

La API queda en `http://localhost:8080`; `GET /api/health` responde
`{"status":"UP"}`. Variables opcionales: `POSTGRES_HOST`,
`POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`,
`SERVER_PORT`, `JWT_SECRET` (mínimo 32 bytes), `JWT_EXPIRATION_MS` y
`CORS_ALLOWED_ORIGINS`.

3. Frontend:

```bash
cd frontend
npm install
npm start
```

Queda en `http://localhost:4200` y consume la API en
`http://localhost:8080/api` (se configura en
`src/environments/environment.ts`). Si `npm start` marca *Cannot find
native binding*, hay que borrar `node_modules` y `package-lock.json`
y repetir `npm install`; es un problema de npm con dependencias
opcionales entre sistemas operativos.

## Credenciales de prueba

Usuario `empleado`, contraseña `Empleado123!`, rol `EMPLOYEE`. La
contraseña se guarda solo como hash BCrypt.

## Funcionalidad

- Login con JWT (token de 1 hora). Todo el sistema exige el rol
  `EMPLOYEE`.
- CRUD de clientes, categorías y vehículos, con búsqueda, paginación
  y borrado lógico para no perder el historial.
- Rentas solo con vehículos disponibles. No se permite rentar dos
  veces el mismo vehículo ni traslapar periodos.
- Devoluciones con recálculo por días reales, sin multa. Si el
  vehículo regresa con fallas pasa a mantenimiento.
- Reportes: resumen por periodo, rentas activas y disponibilidad.

Reglas principales: cobro por días calendario con mínimo de un día;
la tarifa se copia a la renta al crearla, para que un cambio de precio
no afecte rentas anteriores; clientes y vehículos con historial no se
eliminan físicamente. El detalle está en `docs/analisis-y-reglas.md` y
los diagramas en `docs/diagramas.md`.

## Patrones utilizados

- Capas controller → service → repository: HTTP, reglas de negocio y
  acceso a datos quedan separados.
- DTOs de entrada y salida; las entidades JPA no se exponen en la API.
- Repository de Spring Data con Specifications para los filtros
  opcionales de búsqueda.
- Manejo centralizado de errores con `@RestControllerAdvice` y un
  formato único `ApiError`.
- Borrado lógico con la bandera `active`.
- En Angular: componentes standalone, guard de rutas, interceptor
  para el JWT y formularios reactivos.

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión y obtener el JWT |
| GET | `/api/auth/me` | Datos del empleado autenticado |
| GET/POST/PUT/DELETE | `/api/customers` | Clientes |
| GET/POST/PUT/DELETE | `/api/vehicle-categories` | Categorías |
| GET/POST/PUT/DELETE | `/api/vehicles` | Vehículos |
| GET/POST | `/api/rentals` | Listar y crear rentas |
| POST | `/api/rentals/{id}/return` | Registrar devolución |
| POST | `/api/rentals/{id}/cancel` | Cancelar renta |
| GET | `/api/reports/summary` | Resumen por periodo |
| GET | `/api/reports/rentals` | Rentas del periodo |
| GET | `/api/reports/active-rentals` | Rentas activas |
| GET | `/api/reports/vehicle-availability` | Disponibilidad |

Salvo el login y `/api/health`, todos requieren el encabezado
`Authorization: Bearer <token>`.

## Cómo probarlo

1. Levantar base de datos, backend y frontend.
2. Entrar en `http://localhost:4200` con el empleado de prueba. El
   resumen muestra 1 renta activa y los vehículos disponibles.
3. Crear una renta en **Nueva renta** y comprobar que el vehículo deja
   de estar disponible y no se puede rentar de nuevo.
4. Devolver la renta y revisar el recálculo y que el vehículo vuelve
   a disponibles.
5. Revisar **Reportes**.

Las pruebas del backend se corren con `cd backend && mvn test`.

## Limitaciones

- Un solo rol (`EMPLOYEE`); no hay registro público ni administración
  de usuarios.
- No hay pagos, reservas públicas ni notificaciones.
- El JWT se guarda en `localStorage`. Para producción convendría una
  cookie `HttpOnly` y HTTPS.
- El secreto JWT y las credenciales por defecto son solo para
  desarrollo local.
