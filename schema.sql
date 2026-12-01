-- Optional: Hibernate creates/updates this automatically (ddl-auto=update).
CREATE DATABASE IF NOT EXISTS theatre_db;
USE theatre_db;

CREATE TABLE IF NOT EXISTS TheatreBookings (
    BookingID    INT PRIMARY KEY AUTO_INCREMENT,
    CustomerName VARCHAR(100) NOT NULL,
    MovieName    VARCHAR(100) NOT NULL,
    ShowDate     DATE         NOT NULL,
    ShowTime     VARCHAR(20)  NOT NULL,
    SeatsBooked  INT          NOT NULL,
    TotalAmount  DECIMAL(10,2) NOT NULL,
    SeatNumbers  VARCHAR(255) NULL          -- e.g. 'A1,A2,A3' (seat map)
);
