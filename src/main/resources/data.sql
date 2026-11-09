INSERT INTO apartments
    (unit_number, floor, bedrooms, bathrooms, square_feet, monthly_rent,
     is_occupied, has_patio, parking_type, pets_allowed, pet_deposit, monthly_pet_rent)
VALUES
    ('A101', 1, 1, 1.0, 720, 1250.00, TRUE,  TRUE,  'Covered Garage', TRUE, 250.00, 25.00),
    ('A102', 1, 2, 1.5, 940, 1550.00, TRUE,  FALSE, 'Open Parking',   FALSE, 0.00,  0.00),
    ('B201', 2, 1, 1.0, 720, 1275.00, FALSE, TRUE,  'Open Parking',   TRUE, 200.00, 20.00);

INSERT INTO users (
    first_name, last_name, email, password_hash, phone, role, is_active, apartment_id
)
SELECT
    'Demo', 'Resident', 'resident@example.com',
    '$2a$10$N9qo8uLOickgx2ZMRZoMye8fOsiTWZqYtkxvXkKm8BMzjT7t/vIdq',
    '555-0100', 'resident', TRUE,
    (SELECT id FROM apartments WHERE unit_number = 'A101')
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE email = 'resident@example.com'
);

INSERT INTO leases (
    resident_id,
    apartment_id,
    start_date,
    end_date,
    monthly_rent,
    security_deposit,
    status
)
SELECT
    u.id,
    a.id,
    DATE '2026-01-01',
    DATE '2026-12-31',
    1250.00,
    1250.00,
    'active'
FROM users u
JOIN apartments a ON a.unit_number = 'A101'
WHERE u.email = 'resident@example.com'
  AND NOT EXISTS (
      SELECT 1
      FROM leases l
      WHERE l.resident_id = u.id
        AND l.status = 'active'
  );

INSERT INTO payments (
    resident_id,
    lease_id,
    amount,
    payment_month,
    payment_method,
    status,
    confirmation_number
)
SELECT
    u.id,
    l.id,
    1250.00,
    DATE '2026-11-01',
    'Credit Card',
    'confirmed',
    'BM-DEMO-2026-11'
FROM users u
JOIN leases l ON l.resident_id = u.id
WHERE u.email = 'resident@example.com'
  AND l.status = 'active'
  AND NOT EXISTS (
      SELECT 1
      FROM payments p
      WHERE p.confirmation_number = 'BM-DEMO-2026-11'
  );

INSERT INTO announcements (
    title,
    message,
    category,
    priority,
    is_published
)
SELECT
    'Welcome to the Blue Moon community',
    'Welcome! Check this page for property updates and important resident information.',
    'Community',
    'Normal',
    TRUE
WHERE NOT EXISTS (
    SELECT 1
    FROM announcements
    WHERE title = 'Welcome to the Blue Moon community'
);

INSERT INTO resident_vehicles (
    resident_id,
    vehicle_year,
    make,
    model,
    color,
    license_plate,
    license_state,
    parking_space_number
)
SELECT
    u.id,
    2022,
    'Toyota',
    'Camry',
    'Blue',
    'BMTEST22',
    'TX',
    'A-12'
FROM users u
WHERE u.email = 'resident@example.com'
  AND NOT EXISTS (
      SELECT 1
      FROM resident_vehicles v
      WHERE v.license_plate = 'BMTEST22'
  );
INSERT INTO users (
    first_name,
    last_name,
    email,
    password_hash,
    phone,
    role,
    is_active,
    apartment_id
)
SELECT
    'Demo',
    'Admin',
    'admin@example.com',
    '$2a$10$N9qo8uLOickgx2ZMRZoMye8fOsiTWZqYtkxvXkKm8BMzjT7t/vIdq',
    '555-0101',
    'admin',
    TRUE,
    NULL
WHERE NOT EXISTS (
    SELECT 1
    FROM users
    WHERE email = 'admin@example.com'
);