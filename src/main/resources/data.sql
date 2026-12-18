-- =====================================================================
-- Dati iniziali (eseguiti dopo la creazione dello schema da parte di Hibernate)
-- Gli ID sono generati dal DB: le FK si risolvono con sotto-query, così la
-- sequenza IDENTITY resta allineata per gli inserimenti successivi via API.
-- =====================================================================

-- ---------------------------------------------------------------------
-- UTENTI (password in BCrypt, cost 10)
--   admin@restaurant.it      / Admin123!     -> ADMIN
--   staff@restaurant.it      / Staff123!     -> STAFF
--   mario.rossi@email.it     / Customer123!  -> CUSTOMER
--   giulia.bianchi@email.it  / Customer123!  -> CUSTOMER
-- ---------------------------------------------------------------------
INSERT INTO users (full_name, email, password, role, enabled) VALUES
('Amministratore Ristorante', 'admin@restaurant.it',
 '$2a$10$ZQ7eO5X/x33N3zmfkuvei.Al78MmLmRnB.gZv6HBVxDC0i6rU2eX6', 'ADMIN', TRUE),
('Luca Staff', 'staff@restaurant.it',
 '$2a$10$sk/BGT.ahyXhZpsGVSUoourIm5lUEBEtjcaDtgyodISaJixjVthsq', 'STAFF', TRUE),
('Mario Rossi', 'mario.rossi@email.it',
 '$2a$10$Su8za8H5KgVmxoiAUsekjeyzSjc1vsGmHhZg6WfkvcCOrJa4Cjsz6', 'CUSTOMER', TRUE),
('Giulia Bianchi', 'giulia.bianchi@email.it',
 '$2a$10$Su8za8H5KgVmxoiAUsekjeyzSjc1vsGmHhZg6WfkvcCOrJa4Cjsz6', 'CUSTOMER', TRUE);

-- ---------------------------------------------------------------------
-- TAVOLI: 2, 2, 4, 4, 6, 8 coperti (capienza totale 26)
-- ---------------------------------------------------------------------
INSERT INTO restaurant_tables (table_number, seats, active) VALUES
(1, 2, TRUE),
(2, 2, TRUE),
(3, 4, TRUE),
(4, 4, TRUE),
(5, 6, TRUE),
(6, 8, TRUE);

-- ---------------------------------------------------------------------
-- PRENOTAZIONI (date relative a oggi)
-- ---------------------------------------------------------------------

-- 1) CONFIRMED - Mario, oggi a cena, 2 persone, tavolo 1
INSERT INTO reservations (user_id, table_id, customer_name, customer_email, reservation_date, time_slot, guests, status)
VALUES ((SELECT id FROM users WHERE email = 'mario.rossi@email.it'),
        (SELECT id FROM restaurant_tables WHERE table_number = 1),
        'Mario Rossi', 'mario.rossi@email.it', CURRENT_DATE, 'DINNER', 2, 'CONFIRMED');

-- 2) COMPLETED - Giulia, oggi a pranzo, 4 persone, tavolo 3
INSERT INTO reservations (user_id, table_id, customer_name, customer_email, reservation_date, time_slot, guests, status)
VALUES ((SELECT id FROM users WHERE email = 'giulia.bianchi@email.it'),
        (SELECT id FROM restaurant_tables WHERE table_number = 3),
        'Giulia Bianchi', 'giulia.bianchi@email.it', CURRENT_DATE, 'LUNCH', 4, 'COMPLETED');

-- 3) CANCELLED - Mario, domani a cena, 6 persone, tavolo 5
INSERT INTO reservations (user_id, table_id, customer_name, customer_email, reservation_date, time_slot, guests, status)
VALUES ((SELECT id FROM users WHERE email = 'mario.rossi@email.it'),
        (SELECT id FROM restaurant_tables WHERE table_number = 5),
        'Mario Rossi', 'mario.rossi@email.it', DATEADD('DAY', 1, CURRENT_DATE), 'DINNER', 6, 'CANCELLED');

-- 4) CONFIRMED - Giulia, tra 2 giorni a pranzo, 3 persone, tavolo 3
INSERT INTO reservations (user_id, table_id, customer_name, customer_email, reservation_date, time_slot, guests, status)
VALUES ((SELECT id FROM users WHERE email = 'giulia.bianchi@email.it'),
        (SELECT id FROM restaurant_tables WHERE table_number = 3),
        'Giulia Bianchi', 'giulia.bianchi@email.it', DATEADD('DAY', 2, CURRENT_DATE), 'LUNCH', 3, 'CONFIRMED');
