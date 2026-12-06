-- OPTIONAL: run after the app has started once (so the table and SeatNumbers column exist).
-- TotalAmount = SeatsBooked x ticket price (ticket prices: 100, 150, 200, 250, 300, 350).
USE theatre_db;
INSERT INTO TheatreBookings (CustomerName, MovieName, ShowDate, ShowTime, SeatsBooked, TotalAmount, SeatNumbers) VALUES
('Asha Rao',     'Kantara', '2026-12-05', '17:00', 3,  750.00, 'E4,E5,E6'),
('Ravi Shetty',  'Kantara', '2026-12-05', '20:30', 2,  500.00, 'F5,F6'),
('Meena Kamath', 'Leo',     '2026-12-06', '17:00', 4, 1000.00, 'D3,D4,D5,D6'),
('Asha Rao',     'Leo',     '2026-12-07', '13:30', 2,  600.00, 'G7,G8'),
('Suresh Naik',  'Jawan',   '2026-12-07', '20:30', 5, 1500.00, 'C2,C3,C4,C5,C6');
