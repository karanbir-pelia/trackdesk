INSERT INTO customers (id, name, email, phone) VALUES (1, 'Alice Johnson', 'alice@example.com', '555-0101');
INSERT INTO customers (id, name, email, phone) VALUES (2, 'Bob Smith', 'bob@example.com', '555-0102');
INSERT INTO customers (id, name, email, phone) VALUES (3, 'Carol White', 'carol@example.com', '555-0103');

INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (1, 'Login issue', 'Cannot log into account', 'OPEN', 'HIGH', 1);
INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (2, 'Billing error', 'Charged twice in March', 'IN_PROGRESS', 'HIGH', 1);
INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (3, 'Feature request', 'Add dark mode', 'OPEN', 'LOW', 2);
INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (4, 'Password reset', 'Reset link not received', 'RESOLVED', 'MEDIUM', 3);
INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (5, 'App crash on startup', 'iOS app crashes immediately', 'OPEN', 'HIGH', 2);
INSERT INTO tickets (id, title, description, status, priority, customer_id) VALUES (6, 'Export not working', 'CSV export produces empty file', 'IN_PROGRESS', 'MEDIUM', 3);

-- Advance auto-increment sequences past seeded IDs to prevent PK collisions
ALTER TABLE customers ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tickets ALTER COLUMN id RESTART WITH 100;
