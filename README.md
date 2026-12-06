**Live demo:** https://theatre-booking-system-443w.onrender.com

**Source code:** https://github.com/AdithyaG05/theatre-booking-system


# Theatre Ticket Booking Management System

Full-stack mini project: HTML5 + CSS3 + Bootstrap 5 + JavaScript (fetch) frontend, Spring Boot 3 REST API, Spring Data JPA, MySQL.

## Architecture (4 layers)
| Layer | Classes |
|---|---|
| 1 Presentation | `TheatreController` (`/api/v1/theatre-bookings`), `static/index.html`, `css/style.css`, `js/app.js` |
| 2 Business logic | `TheatreService`, `TheatreServiceImpl` (seats > 0, HH:mm check, seat availability per show, TotalAmount = SeatsBooked x UnitPrice) |
| 3 Persistence | `TheatreBooking` entity, `TheatreRepository` (`findByShowDate`, `findByMovieNameIgnoreCase`, `findByCustomerNameIgnoreCase`) |
| 4 Database | MySQL table `TheatreBookings` |

## Setup
1. Install JDK 17+, Maven, MySQL.
2. Edit `src/main/resources/application.properties` (DB username/password).
3. Run `mvn spring-boot:run`
4. Open http://localhost:8080

The table is created automatically (`ddl-auto=update`); `schema.sql` is provided for reference.

## API endpoints
| Operation | Method | Path | Input | Output | Status |
|---|---|---|---|---|---|
| BookingAdd | POST | `/api/v1/theatre-bookings` | Body: TheatreBookingDTO | TheatreBookingDTO | 201 |
| BookingDisplay | GET | `/api/v1/theatre-bookings` | none | List | 200 |
| BookingGetById | GET | `/api/v1/theatre-bookings/{id}` | Path: id | DTO | 200 / 404 |
| BookingUpdate | PUT | `/api/v1/theatre-bookings/{id}` | Path: id, Body: DTO | DTO | 200 / 400 / 404 |
| BookingCancel | DELETE | `/api/v1/theatre-bookings/{id}` | Path: id | Void | 204 / 404 |
| Rep: Date | GET | `/api/v1/theatre-bookings/reports/date?showDate=2026-12-01` | Query | List | 200 |
| Rep: Movie | GET | `/api/v1/theatre-bookings/reports/movie?movieName=Kantara` | Query | List | 200 |
| Rep: Customer | GET | `/api/v1/theatre-bookings/reports/customer?customerName=Asha` | Query | List | 200 |
| Extra: Options | GET | `/api/v1/theatre-bookings/options` | none | `{movies[], prices[]}` | 200 |
| Extra: Seat map | GET | `/api/v1/theatre-bookings/seats?movieName=Leo&showDate=2026-12-06&showTime=17:00` | Query | `{rows, seatsPerRow, totalSeats, seatsLeft, bookedSeats[]}` | 200 |
| Extra: Summary | GET | `/api/v1/theatre-bookings/reports/summary` | none | `{totalBookings, seatsSold, revenue, shows, byMovie[]}` | 200 |
| Extra: Availability | GET | `/api/v1/theatre-bookings/availability?movieName=Leo&showDate=2026-12-06&showTime=18:30` | Query | `{totalSeats, seatsLeft}` | 200 |

The PDF spec table writes the base path as `/api/v1/theatrebookings`; that path works too.

Sample POST body:
```json
{ "customerName": "Asha Rao", "movieName": "Kantara", "showDate": "2026-12-05",
  "showTime": "18:30", "seatsBooked": 3, "unitPrice": 250.00 }
```
Validation errors return structured JSON:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "errors": { "seatsBooked": "Seats booked must be greater than 0" } }
```

## Validation
- Client: HTML5 `required`, `min`, `type=date/time/number` + Bootstrap validation feedback.
- Server: `@NotBlank`, `@NotNull`, `@Min`/`@Max`, `@DecimalMin` on the DTO and entity; service checks (seats > 0, time format `HH:mm`,
  seat availability: each show has 100 seats, so booking more than the seats left returns 400); `@RestControllerAdvice` for 400/404.

## Real-theatre features
- **Seat map:** 10 x 10 seats (rows A-J, seats 1-10). Click seats to select; seats taken by other bookings for the same movie, date and time are greyed out. Booking a taken seat returns 400 (`Seat A1 already booked for this show`).
- **Drop-downs:** the movie and the ticket price are chosen from drop-down lists (loaded from `GET /options`; prices 100-350). The total is calculated automatically as seats selected x ticket price, live in the form and again on the server.
- **Customer name:** only capital and small letters (and spaces) are accepted. Other characters are blocked while typing with JavaScript event listeners (`beforeinput` and `input`), and the server also validates the name with `@Pattern`.
- **Show slots:** 10:00, 13:30, 17:00 and 20:30 (the API accepts any `HH:mm`).
- **Ticket:** after confirming, a printable ticket with reference `TKT00012`; the "Ticket" button on each row reopens it.
- **Dashboard:** bookings, seats sold, shows and revenue, plus a per-movie breakdown.
- Cancelling a booking frees its seats. The extra column `SeatNumbers` (VARCHAR 255, nullable) stores the chosen seats, for example `A1,A2`.

## Sample data (optional)
Run `sample-data.sql` in MySQL Workbench after the first start, or add bookings from the UI.


## Screenshots

![Home](screenshots/home.png.png)
![TicketBooking](screenshots/ticketBooking.png.png)
![Seat map](screenshots/seatmap.png.png)
![Ticket](screenshots/ticket.png.png)
![Report by date](screenshots/report-date.png.png)
![API JSON](screenshots/api-json.png.png)
![MySQL table](screenshots/mysql.png.png)
