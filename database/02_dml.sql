-- Datos iniciales y de prueba. Empleado: empleado / Empleado123! (hash BCrypt)

BEGIN;

-- Empleado inicial: necesario porque no hay registro público
-- ni rol administrador en esta versión.
INSERT INTO employees (
    id, employee_number, full_name, birth_date, phone,
    username, password_hash, role, active
) VALUES (
    1, 'EMP-001', 'Empleado de Prueba', DATE '1995-04-12', '555-010-1001',
    'empleado',
    '$2a$10$jlPc8QHFRSW9nhj6qF6.rewTZY8V6eguq8BqRCBQrzu98vcvqsm3q',
    'EMPLOYEE', TRUE
)
ON CONFLICT (id) DO NOTHING;

-- Categorías
INSERT INTO vehicle_categories (id, name, description, active) VALUES
    (1, 'Económico', 'Vehículos compactos de bajo consumo', TRUE),
    (2, 'Sedán', 'Vehículos familiares de cuatro puertas', TRUE),
    (3, 'SUV', 'Vehículos utilitarios con mayor espacio', TRUE)
ON CONFLICT (id) DO NOTHING;

-- Clientes de prueba
INSERT INTO customers (
    id, full_name, address, birth_date, phone, active
) VALUES
    (1, 'Ana Martínez', 'Av. Reforma 100, Ciudad de México',
     DATE '1992-03-18', '555-100-2001', TRUE),
    (2, 'Carlos Ramírez', 'Calle Juárez 250, Guadalajara',
     DATE '1988-07-25', '555-100-2002', TRUE),
    (3, 'Lucía Fernández', 'Blvd. Díaz Ordaz 480, Monterrey',
     DATE '1996-11-02', '555-100-2003', TRUE),
    (4, 'Miguel Torres', 'Av. Universidad 75, Puebla',
     DATE '1990-01-30', '555-100-2004', TRUE)
ON CONFLICT (id) DO NOTHING;

-- Vehículos de prueba
-- El vehículo 2 está RENTED porque tiene la renta activa semilla.
-- El vehículo 6 está en MAINTENANCE y no debe poder rentarse.
INSERT INTO vehicles (
    id, category_id, brand, model, model_year, license_plate,
    color, daily_rate, status, condition_notes, active
) VALUES
    (1, 1, 'Nissan', 'March', 2022, 'ECO-101',
     'Blanco', 550.00, 'AVAILABLE', 'Sin daños visibles', TRUE),
    (2, 1, 'Chevrolet', 'Onix', 2023, 'ECO-102',
     'Gris', 620.00, 'RENTED', 'Entregado en buen estado', TRUE),
    (3, 2, 'Toyota', 'Corolla', 2024, 'SED-201',
     'Plata', 890.00, 'AVAILABLE', 'Sin daños visibles', TRUE),
    (4, 2, 'Honda', 'Civic', 2023, 'SED-202',
     'Negro', 950.00, 'AVAILABLE', 'Rayón leve en defensa trasera', TRUE),
    (5, 3, 'Kia', 'Seltos', 2024, 'SUV-301',
     'Azul', 1250.00, 'AVAILABLE', 'Sin daños visibles', TRUE),
    (6, 3, 'Toyota', 'RAV4', 2022, 'SUV-302',
     'Blanco', 1450.00, 'MAINTENANCE',
     'Falla mecánica reportada; no disponible para renta', TRUE)
ON CONFLICT (id) DO NOTHING;

-- Rentas de prueba con fechas relativas a CURRENT_DATE para que
-- los reportes siempre tengan una renta activa y devueltas.
--
-- Renta 1: devuelta a tiempo, 3 días x 890 = 2670.
-- Renta 2: activa, periodo planeado de 3 días x 620 = 1860.
-- Renta 3: devuelta un día tarde; se recalcula a
--          3 días reales x 1250 = 3750, sin multa adicional.
INSERT INTO rentals (
    id, customer_id, vehicle_id, employee_id,
    start_date, planned_end_date, actual_return_date, status,
    initial_condition, final_condition, return_observations,
    applied_daily_rate, billed_days, total_amount
) VALUES
    (
        1, 1, 3, 1,
        CURRENT_DATE - INTERVAL '10 days',
        CURRENT_DATE - INTERVAL '7 days',
        CURRENT_DATE - INTERVAL '7 days',
        'RETURNED',
        'Sin daños visibles', 'Sin daños visibles', 'Devolución a tiempo',
        890.00, 3, 2670.00
    ),
    (
        2, 2, 2, 1,
        CURRENT_DATE - INTERVAL '1 day',
        CURRENT_DATE + INTERVAL '2 days',
        NULL,
        'ACTIVE',
        'Entregado en buen estado', NULL, NULL,
        620.00, 3, 1860.00
    ),
    (
        3, 3, 5, 1,
        CURRENT_DATE - INTERVAL '20 days',
        CURRENT_DATE - INTERVAL '18 days',
        CURRENT_DATE - INTERVAL '17 days',
        'RETURNED',
        'Sin daños visibles', 'Sin daños visibles',
        'Devolución un día después de lo planeado',
        1250.00, 3, 3750.00
    )
ON CONFLICT (id) DO NOTHING;

-- Ajustar secuencias después de insertar IDs explícitos
SELECT setval(
    pg_get_serial_sequence('employees', 'id'),
    COALESCE((SELECT MAX(id) FROM employees), 1),
    TRUE
);
SELECT setval(
    pg_get_serial_sequence('customers', 'id'),
    COALESCE((SELECT MAX(id) FROM customers), 1),
    TRUE
);
SELECT setval(
    pg_get_serial_sequence('vehicle_categories', 'id'),
    COALESCE((SELECT MAX(id) FROM vehicle_categories), 1),
    TRUE
);
SELECT setval(
    pg_get_serial_sequence('vehicles', 'id'),
    COALESCE((SELECT MAX(id) FROM vehicles), 1),
    TRUE
);
SELECT setval(
    pg_get_serial_sequence('rentals', 'id'),
    COALESCE((SELECT MAX(id) FROM rentals), 1),
    TRUE
);

COMMIT;
