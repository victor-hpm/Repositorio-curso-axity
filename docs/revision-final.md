# Revisión final contra los requerimientos

Contraste del proyecto entregado contra el documento de requerimientos
del sistema de renta de vehículos.

## Versiones recomendadas

| Requerido | Entregado | Estado |
|---|---|---|
| PostgreSQL 17 con Docker Compose | PostgreSQL 17, `docker-compose.yml` | ✅ |
| Java 21 | Java 21 | ✅ |
| Maven 3.6.3 o superior | Maven 3.9 | ✅ |
| Spring Boot 4.2.0 | Spring Boot 4.2.0 | ✅ |
| Angular 22 | Angular 22.3 | ✅ |
| Node.js 24 LTS | Compatible con Node 20.19+, 22.12+ y 24+ | ✅ |

## Alcance

| Requerimiento | Estado |
|---|---|
| Backend con servicios REST | ✅ |
| Frontend web Angular | ✅ |
| Base de datos relacional | ✅ |
| Autenticación JWT, único rol `EMPLOYEE` | ✅ |
| Reglas de negocio y validaciones | ✅ |
| Reportes básicos | ✅ |
| Pruebas unitarias | ✅ 27 pruebas |
| Docker para la base de datos local | ✅ |
| Control de versiones con Git | ⚠️ Pendiente crear el repositorio público |

## Funcionalidad

| Requerimiento | Estado |
|---|---|
| Categorías Económico, Sedán y SUV | ✅ Datos semilla y CRUD |
| Gestión de vehículos con categoría, tarifa y estado | ✅ |
| Estado inicial y final del vehículo en la renta | ✅ Condición inicial y final registradas |
| Vehículo con fallas no disponible | ✅ Pasa a `MAINTENANCE` al devolverlo con fallas |
| Clientes con nombre, dirección, fecha de nacimiento y teléfono | ✅ |
| Rentas relacionando cliente, vehículo y periodo | ✅ |
| Devolución que actualiza estado y disponibilidad | ✅ |
| Vehículo en renta activa no asignable a otra operación | ✅ Validación en servicio y restricción en base de datos |
| Reporte de rentas realizadas | ✅ Rentas por periodo |
| Reporte de rentas activas | ✅ |
| Reporte de disponibilidad de vehículos | ✅ |
| Empleado con nombre, número de empleado, fecha de nacimiento y teléfono | ✅ Tabla `employees` y dato semilla |

## Consideraciones técnicas

| Requerimiento | Estado |
|---|---|
| Separación de responsabilidades por capas | ✅ controller / service / repository |
| DTOs | ✅ Entrada y salida en toda la API |
| Validación de datos de entrada | ✅ Bean Validation y reglas de negocio |
| Manejo centralizado de errores | ✅ Formato único `ApiError` |
| Principios SOLID y patrones | ✅ Documentados en el README |
| Pruebas unitarias | ✅ 27, todas en verde |
| Endpoints protegidos por rol | ✅ JWT con rol `EMPLOYEE` |

## Puntos de entrega

| Entregable | Estado |
|---|---|
| Archivo DDL | ✅ `database/01_ddl.sql` |
| Archivo DML | ✅ `database/02_dml.sql` |
| Proyecto Java/Maven con los endpoints | ✅ `backend/` |
| Proyecto Angular con las pantallas | ✅ `frontend/` |
| Documentación técnica | ✅ `docs/documentacion-tecnica.md` |
| Pasos previos: diagramas, algoritmos, pseudocódigo | ✅ `docs/diagramas.md` y análisis |
| Pasos para probar el aplicativo | ✅ Sección en `README.md` |
| README con herramientas, configuración, ejecución, explicación y patrones | ✅ `README.md` |
| Repositorio Git público (GitHub o GitLab) | ⚠️ Pendiente: crear y subir |

## Pendientes

1. Crear el repositorio Git público y subir el proyecto.
2. Opcional: probar desde una copia limpia siguiendo solo el README.
