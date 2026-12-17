# Diagramas del sistema de renta de vehículos

Diagramas en Mermaid, listos para renderizarse en GitHub o GitLab.

## 1. Diagrama de casos de uso

```mermaid
flowchart LR
    employee(["EMPLOYEE"])

    subgraph system["Sistema de renta de vehículos"]
        login(["CU-01 Iniciar sesión"])
        customers(["CU-02 Gestionar clientes"])
        categories(["CU-03 Gestionar categorías"])
        vehicles(["CU-04 Gestionar vehículos"])
        availability(["CU-05 Consultar disponibilidad"])
        rental(["CU-06 Registrar renta"])
        returnVehicle(["CU-07 Registrar devolución"])
        reports(["CU-08 Consultar reportes"])
    end

    employee --> login
    employee --> customers
    employee --> categories
    employee --> vehicles
    employee --> availability
    employee --> rental
    employee --> returnVehicle
    employee --> reports
```

## 2. Diagrama entidad-relación

```mermaid
erDiagram
    EMPLOYEES ||--o{ RENTALS : registers
    CUSTOMERS ||--o{ RENTALS : makes
    VEHICLE_CATEGORIES ||--o{ VEHICLES : classifies
    VEHICLES ||--o{ RENTALS : "is rented in"

    EMPLOYEES {
        bigint id PK
        varchar employee_number UK
        varchar full_name
        date birth_date
        varchar phone
        varchar username UK
        varchar password_hash
        varchar role
        boolean active
    }

    CUSTOMERS {
        bigint id PK
        varchar full_name
        varchar address
        date birth_date
        varchar phone
        boolean active
    }

    VEHICLE_CATEGORIES {
        bigint id PK
        varchar name UK
        varchar description
        boolean active
    }

    VEHICLES {
        bigint id PK
        bigint category_id FK
        varchar brand
        varchar model
        int model_year
        varchar license_plate UK
        varchar color
        numeric daily_rate
        varchar status
        text condition_notes
        boolean active
    }

    RENTALS {
        bigint id PK
        bigint customer_id FK
        bigint vehicle_id FK
        bigint employee_id FK
        date start_date
        date planned_end_date
        date actual_return_date
        varchar status
        text initial_condition
        text final_condition
        text return_observations
        numeric applied_daily_rate
        int billed_days
        numeric total_amount
    }
```

### Lectura del modelo

- Un empleado registra muchas rentas.
- Un cliente puede tener muchas rentas a lo largo del tiempo.
- Una categoría clasifica muchos vehículos.
- Un vehículo puede aparecer en muchas rentas históricas, pero solo puede
  tener una renta activa que ocupe un periodo determinado.
- La devolución se guarda en la misma renta, porque en esta versión cada renta
  tiene como máximo una devolución.
- `applied_daily_rate` conserva la tarifa usada aunque después cambie el precio
  del vehículo.

## 3. Diagrama de componentes

```mermaid
flowchart LR
    employee(["Empleado"])
    angular["Frontend Angular\nLogin, clientes, vehículos,\nrentas, devoluciones y reportes"]
    interceptor["Interceptor JWT\nAuthorization: Bearer"]
    api["API REST Spring Boot\nControllers, services, DTOs\ny validaciones"]
    security["Seguridad\nFiltro JWT y rol EMPLOYEE"]
    domain["Reglas de negocio\nDisponibilidad, traslapes,\ndevoluciones y cálculo"]
    repositories["Repositories\nSpring Data JPA"]
    postgres[("PostgreSQL 17\nDocker")]

    employee --> angular
    angular --> interceptor
    interceptor --> api
    api --> security
    api --> domain
    domain --> repositories
    repositories --> postgres
```

## 4. Secuencia: registrar una renta

```mermaid
sequenceDiagram
    actor Employee as Empleado
    participant UI as Angular
    participant API as API Spring Boot
    participant Service as RentalService
    participant DB as PostgreSQL

    Employee->>UI: Selecciona cliente, vehículo y fechas
    UI->>API: POST /api/rentals con JWT
    API->>Service: Crear renta
    Service->>DB: Consultar cliente y vehículo
    Service->>DB: Verificar estado y rentas traslapadas

    alt Vehículo disponible y fechas válidas
        Service->>Service: Calcular días y total
        Service->>DB: Guardar renta ACTIVE
        Service->>DB: Cambiar vehículo a RENTED
        DB-->>Service: Transacción confirmada
        Service-->>API: Renta creada
        API-->>UI: 201 Created
        UI-->>Employee: Confirmación de renta
    else Vehículo ocupado o fechas inválidas
        Service-->>API: Error de validación o conflicto
        API-->>UI: 400 o 409
        UI-->>Employee: Motivo del rechazo
    end
```

## 5. Secuencia: registrar una devolución

```mermaid
sequenceDiagram
    actor Employee as Empleado
    participant UI as Angular
    participant API as API Spring Boot
    participant Service as RentalService
    participant DB as PostgreSQL

    Employee->>UI: Registra condición final y observaciones
    UI->>API: POST /api/rentals/{id}/return con JWT
    API->>Service: Registrar devolución
    Service->>DB: Consultar renta

    alt La renta está ACTIVE
        Service->>Service: Recalcular total si aplica
        Service->>DB: Marcar renta RETURNED
        alt Vehículo sin fallas
            Service->>DB: Cambiar vehículo a AVAILABLE
        else Vehículo con fallas
            Service->>DB: Cambiar vehículo a MAINTENANCE
        end
        DB-->>Service: Transacción confirmada
        Service-->>API: Devolución registrada
        API-->>UI: 200 OK
        UI-->>Employee: Confirmación de devolución
    else La renta no está activa
        Service-->>API: Error de conflicto
        API-->>UI: 409 Conflict
        UI-->>Employee: La renta ya fue devuelta o cancelada
    end
```

## 6. Estados del vehículo

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> RENTED: se crea una renta
    AVAILABLE --> MAINTENANCE: se detectan fallas
    AVAILABLE --> OUT_OF_SERVICE: se retira temporalmente
    RENTED --> AVAILABLE: devolución sin fallas
    RENTED --> MAINTENANCE: devolución con fallas
    MAINTENANCE --> AVAILABLE: reparación terminada
    OUT_OF_SERVICE --> AVAILABLE: vuelve a la flotilla
```

## 7. Estados de la renta

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: se registra la renta
    ACTIVE --> RETURNED: se registra la devolución
    ACTIVE --> CANCELLED: cancelación opcional
    RETURNED --> [*]
    CANCELLED --> [*]
```

## 8. Pseudocódigo de las reglas centrales

### Crear renta

```text
función crearRenta(clienteId, vehículoId, fechaInicio, fechaFin, condiciónInicial):
    validar que el empleado esté autenticado
    validar que fechaFin sea posterior a fechaInicio
    buscar cliente; si no existe, rechazar
    buscar vehículo; si no existe, rechazar
    si vehículo.estado != AVAILABLE, rechazar
    si existe renta ACTIVE del vehículo que se traslape, rechazar

    días = días calendario entre fechaInicio y fechaFin, mínimo 1
    total = días * vehículo.tarifaDiaria

    en una transacción:
        guardar renta ACTIVE con tarifa aplicada, días y total
        cambiar vehículo a RENTED

    devolver la renta creada
```

### Registrar devolución

```text
función registrarDevolución(rentaId, fechaReal, condiciónFinal, observaciones, tieneFallas):
    validar que el empleado esté autenticado
    buscar renta; si no existe, rechazar
    si renta.estado != ACTIVE, rechazar

    díasReales = días calendario entre renta.fechaInicio y fechaReal, mínimo 1
    totalFinal = díasReales * renta.tarifaAplicada

    en una transacción:
        guardar fechaReal, condiciónFinal y observaciones
        actualizar días cobrados y total
        cambiar renta a RETURNED
        si tieneFallas:
            cambiar vehículo a MAINTENANCE
        si no:
            cambiar vehículo a AVAILABLE

    devolver la renta actualizada
```
