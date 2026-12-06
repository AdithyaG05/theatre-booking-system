package com.theatre.service;

import com.theatre.dto.TheatreBookingDTO;
import com.theatre.entity.TheatreBooking;
import com.theatre.exception.InvalidBookingException;
import com.theatre.exception.ResourceNotFoundException;
import com.theatre.repository.TheatreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TheatreServiceImpl implements TheatreService {

    /** 24-hour HH:mm, e.g. 18:30 */
    private static final Pattern TIME_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    /** Seat labels: rows A-J, seats 1-10 (10 x 10 = 100 seats). */
    private static final Pattern SEAT_PATTERN = Pattern.compile("^[A-J]([1-9]|10)$");
    private static final int ROWS = 10;
    private static final int SEATS_PER_ROW = 10;
    private static final int TOTAL_SEATS = ROWS * SEATS_PER_ROW;

    /** Movies offered in the drop-down. */
    private static final List<String> MOVIES = List.of(
            "Kantara", "Leo", "Jawan", "Pushpa 2", "Salaar", "KGF Chapter 2", "RRR", "Jailer");

    /** Seat class prices by row: A-C Silver 150, D-H Gold 250, I-J Platinum 350. */
    private static int rowPrice(char row) {
        if (row <= 'C') return 150;
        if (row <= 'H') return 250;
        return 350;
    }

    private static final Comparator<String> SEAT_ORDER =
            Comparator.comparing((String s) -> s.charAt(0))
                    .thenComparingInt(s -> Integer.parseInt(s.substring(1)));

    private final TheatreRepository repository;

    public TheatreServiceImpl(TheatreRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public TheatreBookingDTO addBooking(TheatreBookingDTO dto) {
        validate(dto);
        checkSeatAvailability(dto, null);
        TheatreBooking entity = new TheatreBooking();
        copyToEntity(dto, entity);
        return toDto(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getAllBookings() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TheatreBookingDTO getBookingById(Integer id) {
        return toDto(find(id));
    }

    @Override
    @Transactional
    public TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO dto) {
        TheatreBooking entity = find(id);
        validate(dto);
        checkSeatAvailability(dto, id);
        copyToEntity(dto, entity);
        return toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void cancelBooking(Integer id) {
        repository.delete(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> reportByDate(LocalDate showDate) {
        return repository.findByShowDate(showDate).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> reportByMovie(String movieName) {
        return repository.findByMovieNameIgnoreCase(movieName.trim()).stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> reportByCustomer(String customerName) {
        return repository.findByCustomerNameIgnoreCase(customerName.trim()).stream().map(this::toDto).toList();
    }

    @Override
    public int totalSeats() {
        return TOTAL_SEATS;
    }

    @Override
    @Transactional(readOnly = true)
    public int seatsLeft(String movieName, LocalDate showDate, String showTime, Integer excludeId) {
        long booked = repository.sumSeatsForShow(movieName.trim(), showDate, showTime.trim(),
                excludeId == null ? -1 : excludeId);
        return (int) Math.max(0, TOTAL_SEATS - booked);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> seatMap(String movieName, LocalDate showDate, String showTime, Integer excludeId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rows", ROWS);
        m.put("seatsPerRow", SEATS_PER_ROW);
        m.put("totalSeats", TOTAL_SEATS);
        m.put("seatsLeft", seatsLeft(movieName, showDate, showTime, excludeId));
        m.put("bookedSeats", bookedSeats(movieName, showDate, showTime, excludeId));
        Map<String, Integer> prices = new LinkedHashMap<>();
        for (char r = 'A'; r < 'A' + ROWS; r++) {
            prices.put(String.valueOf(r), rowPrice(r));
        }
        m.put("rowPrices", prices);
        return m;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> summary() {
        List<TheatreBooking> all = repository.findAll();

        BigDecimal revenue = all.stream().map(TheatreBooking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int seats = all.stream().mapToInt(TheatreBooking::getSeatsBooked).sum();
        long shows = all.stream()
                .map(b -> b.getMovieName().toLowerCase(Locale.ROOT) + "|" + b.getShowDate() + "|" + b.getShowTime())
                .distinct().count();

        Map<String, List<TheatreBooking>> grouped = all.stream().collect(Collectors.groupingBy(
                b -> b.getMovieName().toLowerCase(Locale.ROOT), LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> byMovie = new ArrayList<>();
        for (List<TheatreBooking> list : grouped.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("movieName", list.get(0).getMovieName());
            row.put("bookings", list.size());
            row.put("seats", list.stream().mapToInt(TheatreBooking::getSeatsBooked).sum());
            row.put("revenue", list.stream().map(TheatreBooking::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            byMovie.add(row);
        }
        byMovie.sort((a, b) -> ((BigDecimal) b.get("revenue")).compareTo((BigDecimal) a.get("revenue")));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalBookings", all.size());
        m.put("seatsSold", seats);
        m.put("revenue", revenue);
        m.put("shows", shows);
        m.put("byMovie", byMovie);
        return m;
    }

    @Override
    public Map<String, Object> options() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("movies", MOVIES);
        return m;
    }

    // ---------- helpers ----------

    private TheatreBooking find(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking with id " + id + " not found"));
    }

    private void validate(TheatreBookingDTO dto) {
        if (dto.getSeatsBooked() == null || dto.getSeatsBooked() <= 0) {
            throw new InvalidBookingException("Seats booked must be greater than 0");
        }
        if (dto.getShowTime() == null || !TIME_PATTERN.matcher(dto.getShowTime().trim()).matches()) {
            throw new InvalidBookingException("Show time must be in 24-hour HH:mm format, e.g. 18:30");
        }
        if (dto.getMovieName() == null
                || MOVIES.stream().noneMatch(mv -> mv.equalsIgnoreCase(dto.getMovieName().trim()))) {
            throw new InvalidBookingException("Please choose a movie from the list");
        }
        List<String> seats = parseSeats(dto.getSeatNumbers());
        if (seats.isEmpty() && (dto.getUnitPrice() == null || dto.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new InvalidBookingException("Ticket price must be greater than 0 when no seats are selected");
        }
        if (!seats.isEmpty()) {
            for (String s : seats) {
                if (!SEAT_PATTERN.matcher(s).matches()) {
                    throw new InvalidBookingException("Invalid seat '" + s + "'. Seats run from A1 to J10");
                }
            }
            if (new HashSet<>(seats).size() != seats.size()) {
                throw new InvalidBookingException("The same seat is selected more than once");
            }
            if (seats.size() != dto.getSeatsBooked()) {
                throw new InvalidBookingException("Seats booked must equal the number of selected seats");
            }
        }
    }

    /** Rejects the booking when the show lacks free seats or a chosen seat is already taken. */
    private void checkSeatAvailability(TheatreBookingDTO dto, Integer currentId) {
        int left = seatsLeft(dto.getMovieName(), dto.getShowDate(), dto.getShowTime(), currentId);
        if (dto.getSeatsBooked() > left) {
            throw new InvalidBookingException("Only " + left + " seat" + (left == 1 ? "" : "s")
                    + " left for " + dto.getMovieName().trim() + " on " + dto.getShowDate()
                    + " at " + dto.getShowTime().trim());
        }
        List<String> seats = parseSeats(dto.getSeatNumbers());
        if (!seats.isEmpty()) {
            Set<String> taken = new HashSet<>(
                    bookedSeats(dto.getMovieName(), dto.getShowDate(), dto.getShowTime(), currentId));
            List<String> clash = seats.stream().filter(taken::contains).sorted(SEAT_ORDER).toList();
            if (!clash.isEmpty()) {
                throw new InvalidBookingException("Seat" + (clash.size() == 1 ? " " : "s ")
                        + String.join(", ", clash) + " already booked for this show");
            }
        }
    }

    private List<String> bookedSeats(String movie, LocalDate date, String time, Integer excludeId) {
        return repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(movie.trim(), date, time.trim())
                .stream()
                .filter(b -> excludeId == null || !b.getBookingId().equals(excludeId))
                .flatMap(b -> parseSeats(b.getSeatNumbers()).stream())
                .sorted(SEAT_ORDER)
                .toList();
    }

    private List<String> parseSeats(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toUpperCase(Locale.ROOT))
                .toList();
    }

    private void copyToEntity(TheatreBookingDTO dto, TheatreBooking e) {
        e.setCustomerName(dto.getCustomerName().trim());
        e.setMovieName(dto.getMovieName().trim());
        e.setShowDate(dto.getShowDate());
        e.setShowTime(dto.getShowTime().trim());
        e.setSeatsBooked(dto.getSeatsBooked());
        List<String> seats = parseSeats(dto.getSeatNumbers()).stream().sorted(SEAT_ORDER).toList();
        e.setSeatNumbers(seats.isEmpty() ? null : String.join(",", seats));
        if (!seats.isEmpty()) {
            // each seat is priced by its class (row): total = sum of the chosen seats' prices
            e.setTotalAmount(seats.stream()
                    .map(s -> BigDecimal.valueOf(rowPrice(s.charAt(0))))
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP));
        } else {
            // count-only booking: TotalAmount = SeatsBooked x UnitPrice
            e.setTotalAmount(dto.getUnitPrice()
                    .multiply(BigDecimal.valueOf(dto.getSeatsBooked()))
                    .setScale(2, RoundingMode.HALF_UP));
        }
    }

    private TheatreBookingDTO toDto(TheatreBooking e) {
        TheatreBookingDTO dto = new TheatreBookingDTO();
        dto.setBookingId(e.getBookingId());
        dto.setBookingRef(String.format("TKT%05d", e.getBookingId()));
        dto.setCustomerName(e.getCustomerName());
        dto.setMovieName(e.getMovieName());
        dto.setShowDate(e.getShowDate());
        dto.setShowTime(e.getShowTime());
        dto.setSeatsBooked(e.getSeatsBooked());
        dto.setSeatNumbers(e.getSeatNumbers());
        dto.setTotalAmount(e.getTotalAmount());
        dto.setUnitPrice(e.getSeatsBooked() > 0
                ? e.getTotalAmount().divide(BigDecimal.valueOf(e.getSeatsBooked()), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        return dto;
    }
}
