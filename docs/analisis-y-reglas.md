# Análisis y reglas de negocio

Sistema de renta de vehículos — evaluación final AXITY.

> Documento de trabajo para revisar y ajustar. Las reglas marcadas como
> recomendación son decisiones de diseño que deben justificarse en la entrega.

## 1. Problema y objetivo

Una empresa renta vehículos de forma presencial. El empleado necesita consultar
disponibilidad, registrar la renta por un periodo y registrar la devolución,
evitando asignar el mismo vehículo a dos operaciones o rentar uno con fallas.

Objetivo de esta versión: una aplicación web local para un único tipo de
usuario, `EMPLOYEE`, con autenticación JWT, gestión de clientes, categorías,
vehículos, rentas, devoluciones y reportes básicos.

## 2. Actor

### EMPLOYEE

Empleado autenticado que opera el sistema. Puede:

- Iniciar sesión.
- Gestionar clientes.
- Gestionar categorías y vehículos.
- Consultar disponibilidad.
- Registrar rentas.
- Registrar devoluciones.
- Consultar reportes.

No existe registro público ni administración de roles en esta versión. Debe
existir al menos un empleado cargado previamente en la base de datos.

Datos del empleado solicitados: nombre completo, número de empleado, fecha de
nacimiento y número telefónico. Para autenticarse además necesita una
credencial de acceso y contraseña cifrada.

## 3. Alcance

### Dentro del alcance

- Login con JWT.
- CRUD de clientes.
- CRUD de categorías de vehículos.
- CRUD de vehículos y consulta de disponibilidad.
- Registro de rentas.
- Registro de devoluciones.
- Reportes de rentas realizadas, rentas activas y disponibilidad.
- Base de datos relacional, backend REST y frontend web.
- Pruebas, Docker para la base de datos, Git, documentación y README.

### Fuera del alcance

- Registro público de clientes.
- Reservas en línea hechas por el cliente.
- Pagos, facturación y depósitos.
- Administración de roles y permisos avanzados.
- Interfaz para administrar parámetros generales del negocio.
- Aplicación móvil.

## 4. Requerimientos funcionales

### Autenticación

- **RF-01.** El empleado puede iniciar sesión con sus credenciales.
- **RF-02.** Tras un login correcto, el sistema entrega un JWT.
- **RF-03.** Las operaciones del negocio requieren un JWT válido.

### Clientes

- **RF-04.** El empleado puede crear, consultar, actualizar y eliminar o
  desactivar clientes.
- **RF-05.** Cada cliente registra nombre completo, dirección, fecha de
  nacimiento y número telefónico.

### Categorías y vehículos

- **RF-06.** El empleado puede gestionar categorías como Económico, Sedán y
  SUV.
- **RF-07.** El empleado puede crear, consultar, actualizar y eliminar o
  desactivar vehículos.
- **RF-08.** Cada vehículo pertenece a una categoría y registra sus
  características, tarifa y estado actual.
- **RF-09.** El empleado puede consultar qué vehículos están disponibles.

### Rentas y devoluciones

- **RF-10.** El empleado puede registrar una renta relacionando cliente,
  vehículo, empleado y periodo.
- **RF-11.** Al iniciar la renta se registra el estado o condición actual del
  vehículo.
- **RF-12.** El empleado puede consultar rentas y su detalle.
- **RF-13.** El empleado puede registrar la devolución de una renta activa.
- **RF-14.** Al devolver, se actualizan la condición y la disponibilidad del
  vehículo.

### Reportes

- **RF-15.** El empleado puede consultar rentas realizadas.
- **RF-16.** El empleado puede consultar rentas activas.
- **RF-17.** El empleado puede consultar la disponibilidad de vehículos.

## 5. Requerimientos no funcionales

- **RNF-01.** La solución se ejecuta completamente en entorno local.
- **RNF-02.** PostgreSQL se ejecuta mediante Docker.
- **RNF-03.** Backend y frontend mantienen responsabilidades separadas.
- **RNF-04.** La API valida entradas y maneja errores de forma centralizada.
- **RNF-05.** Se usan DTOs para no exponer directamente las entidades.
- **RNF-06.** Las contraseñas se almacenan cifradas, nunca en texto plano.
- **RNF-07.** El código se versiona con Git.
- **RNF-08.** Las reglas centrales cuentan con pruebas automatizadas.
- **RNF-09.** El README permite ejecutar y probar el sistema desde cero.

## 6. Reglas de negocio

### Seguridad

- **RN-01.** Solo un empleado autenticado puede operar el sistema.
- **RN-02.** En esta versión el único rol válido es `EMPLOYEE`.
- **RN-03.** Un token ausente, vencido o inválido impide acceder a los
  endpoints protegidos.

### Clientes

- **RN-04.** Nombre, dirección, fecha de nacimiento y teléfono son obligatorios.
- **RN-05.** La fecha de nacimiento no puede ser futura.
- **RN-06.** Un cliente con rentas históricas no debe eliminarse físicamente,
  para conservar la trazabilidad. Recomendación: desactivarlo o impedir la
  eliminación con un error de conflicto.

### Vehículos

- **RN-07.** Todo vehículo pertenece a una categoría existente.
- **RN-08.** Las placas deben ser únicas.
- **RN-09.** La tarifa diaria debe ser mayor que cero.
- **RN-10.** Solo un vehículo en estado disponible puede iniciar una renta.
- **RN-11.** Un vehículo rentado, en mantenimiento, fuera de servicio o con
  fallas mecánicas no puede asignarse a una nueva renta.

Estados recomendados:

- `AVAILABLE`: disponible.
- `RENTED`: rentado.
- `MAINTENANCE`: en mantenimiento o con fallas.
- `OUT_OF_SERVICE`: fuera de servicio.

### Rentas

- **RN-12.** Toda renta relaciona exactamente un cliente, un vehículo y el
  empleado que la registra.
- **RN-13.** La fecha de fin debe ser posterior a la fecha de inicio.
- **RN-14.** Un vehículo no puede tener dos rentas activas traslapadas.
- **RN-15.** Al crear la renta, el vehículo cambia a `RENTED` en la misma
  transacción.
- **RN-16.** Se registra la condición inicial del vehículo.
- **RN-17.** El monto se calcula a partir de los días rentados y la tarifa
  diaria vigente al crear la renta.
- **RN-18.** Cambiar después la tarifa del vehículo no debe modificar el monto
  histórico de una renta ya creada. Recomendación: guardar en la renta la
  tarifa aplicada.

Estados recomendados:

- `ACTIVE`: renta en curso.
- `RETURNED`: vehículo devuelto.
- `CANCELLED`: renta cancelada, solo si se decide incluir cancelación.

### Devoluciones

- **RN-19.** Solo puede devolverse una renta activa.
- **RN-20.** Una renta devuelta no puede devolverse otra vez.
- **RN-21.** Al registrar la devolución se guardan fecha real, condición final
  y observaciones.
- **RN-22.** Si el vehículo regresa sin fallas, vuelve a `AVAILABLE`.
- **RN-23.** Si regresa con fallas mecánicas, pasa a `MAINTENANCE` y no queda
  disponible.

### Reportes

- **RN-24.** El reporte de rentas activas incluye solo rentas `ACTIVE`.
- **RN-25.** El reporte de disponibilidad incluye solo vehículos `AVAILABLE`.
- **RN-26.** El reporte de rentas realizadas puede filtrarse por periodo.

## 7. Casos de uso

- **CU-01. Iniciar sesión.**
- **CU-02. Gestionar clientes.**
- **CU-03. Gestionar categorías.**
- **CU-04. Gestionar vehículos.**
- **CU-05. Consultar disponibilidad.**
- **CU-06. Registrar renta.**
- **CU-07. Registrar devolución.**
- **CU-08. Consultar reportes.**

## 8. Flujo principal: registrar una renta

1. El cliente solicita un vehículo presencialmente.
2. El empleado inicia sesión.
3. El empleado busca o registra al cliente.
4. El empleado consulta vehículos disponibles, opcionalmente por categoría.
5. El empleado selecciona vehículo y periodo.
6. El sistema valida cliente, vehículo, fechas y disponibilidad.
7. El empleado registra la condición inicial.
8. El sistema calcula días y monto total.
9. El sistema guarda la renta como `ACTIVE`.
10. El sistema cambia el vehículo a `RENTED`.

### Flujos alternos

- Credenciales incorrectas: no se entrega token.
- Vehículo no disponible: la renta se rechaza sin guardar cambios.
- Fechas inválidas o traslapadas: la renta se rechaza con error de validación
  o conflicto.
- Cliente o vehículo inexistente: la renta se rechaza.

## 9. Flujo principal: registrar una devolución

1. El empleado localiza una renta activa.
2. Registra fecha real de devolución, condición final y observaciones.
3. El sistema valida que la renta siga activa.
4. El sistema marca la renta como `RETURNED`.
5. El sistema actualiza el vehículo a `AVAILABLE` o `MAINTENANCE`, según su
   condición final.

## 10. Decisiones que debes confirmar

Estas decisiones no están completamente detalladas en el documento y deben
quedar justificadas:

1. **Tarifa:** recomendación, guardarla en el vehículo y copiar la tarifa
   aplicada a la renta. La categoría clasifica el vehículo.
2. **Cálculo de días:** recomendación, cobrar días calendario completos con un
   mínimo de un día.
3. **Retraso:** recomendación, si la devolución es posterior a la fecha
   planeada, recalcular el total con los días reales, sin multa adicional.
4. **Cancelación:** recomendación, incluirla solo si no retrasa el flujo
   principal; no es indispensable para demostrar renta y devolución.
5. **Eliminación:** recomendación, impedir eliminar clientes o vehículos con
   historial; permitir desactivarlos o devolver conflicto.
6. **Condición del vehículo:** recomendación, registrar texto de condición y
   observaciones, además del estado operativo.
7. **Credencial de login:** recomendación, usar correo o nombre de usuario
   único, además del número de empleado.
8. **Edad mínima del cliente:** el documento no la exige; no inventarla como
   regla obligatoria salvo que la academia la pida.

## 11. Criterios de aceptación del flujo principal

- Dado un empleado válido, cuando inicia sesión, recibe un JWT.
- Dado un vehículo disponible, cuando se crea una renta válida, la renta queda
  `ACTIVE` y el vehículo `RENTED`.
- Dado un vehículo rentado, cuando se intenta crear otra renta activa, el
  sistema la rechaza.
- Dado un vehículo con fallas, cuando se intenta rentar, el sistema lo rechaza.
- Dada una renta activa, cuando se registra la devolución sin fallas, la renta
  queda `RETURNED` y el vehículo `AVAILABLE`.
- Dada una devolución con fallas, el vehículo queda `MAINTENANCE`.
- Dados datos de prueba conocidos, los reportes muestran rentas realizadas,
  activas y disponibilidad correctas.

## 12. Diagramas pendientes de elaborar

- [ ] Diagrama de casos de uso con actor `EMPLOYEE` y CU-01 a CU-08.
- [ ] Diagrama entidad-relación de empleados, clientes, categorías, vehículos
      y rentas.
- [ ] Diagrama de componentes: Angular, API Spring Boot, seguridad JWT y
      PostgreSQL.
- [ ] Diagrama de secuencia o pseudocódigo para crear renta y registrar
      devolución.
