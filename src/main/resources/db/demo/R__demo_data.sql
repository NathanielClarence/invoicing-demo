-- Demo data, loaded only with the `demo` profile, which ./gradlew bootRun turns on.
-- Two businesses with one user and one customer each. The passwords are in the README; these
-- are their BCrypt hashes. Safe to run again: existing rows are left alone.
INSERT INTO tenant (id, name, currency)
VALUES ('00000000-0000-0000-0000-00000000000a', 'Alice''s Bakery', 'AUD'),
       ('00000000-0000-0000-0000-00000000000b', 'Bob''s Bikes', 'AUD')
ON CONFLICT (id) DO NOTHING;

INSERT INTO tenant_user (id, tenant_id, username, password_hash)
VALUES ('00000000-0000-0000-0001-00000000000a', '00000000-0000-0000-0000-00000000000a', 'alice',
        '$2y$10$m1SC7LvqUa2UcLEZ/SJmJeeX4ubPn.jJLxBPSeedwGXekKLtdHWS2'),
       ('00000000-0000-0000-0001-00000000000b', '00000000-0000-0000-0000-00000000000b', 'bob',
        '$2y$10$lF7FwI6CcTmcRN9qsJ.hbOudg.ZW1uFndmSxIuanij6IUxX1VpI9y')
ON CONFLICT (id) DO NOTHING;

INSERT INTO customer (id, tenant_id, name, email, billing_address)
VALUES ('00000000-0000-0000-0002-00000000000a', '00000000-0000-0000-0000-00000000000a', 'Corner Café',
        'accounts@cornercafe.example', '12 High Street, Fitzroy VIC 3065'),
       ('00000000-0000-0000-0002-00000000000b', '00000000-0000-0000-0000-00000000000b', 'Hillside Cycling Club',
        'treasurer@hillside.example', '4 Ridge Road, Kew VIC 3101')
ON CONFLICT (id) DO NOTHING;
