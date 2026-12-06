package com.theatre.service;

import com.theatre.dto.TheatreBookingDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface TheatreService {
    TheatreBookingDTO addBooking(TheatreBookingDTO dto);
    List<TheatreBookingDTO> getAllBookings();
    TheatreBookingDTO getBookingById(Integer id);
    TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO dto);
    void cancelBooking(Integer id);
    List<TheatreBookingDTO> reportByDate(LocalDate showDate);
    List<TheatreBookingDTO> reportByMovie(String movieName);
    List<TheatreBookingDTO> reportByCustomer(String customerName);

    /** Movies and ticket prices offered in the drop-down lists. */
    Map<String, Object> options();

    /** Total seats in the screen for one show. */
    int totalSeats();

    /** Seats still free for a show; excludeId is the booking being edited (or null). */
    int seatsLeft(String movieName, LocalDate showDate, String showTime, Integer excludeId);

    /** Seat map data for one show: rows, seatsPerRow, totalSeats, seatsLeft, bookedSeats. */
    Map<String, Object> seatMap(String movieName, LocalDate showDate, String showTime, Integer excludeId);

    /** Dashboard numbers: bookings, seats sold, revenue, shows and a per-movie breakdown. */
    Map<String, Object> summary();
}
