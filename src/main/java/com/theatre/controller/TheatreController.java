package com.theatre.controller;

import com.theatre.dto.TheatreBookingDTO;
import com.theatre.service.TheatreService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Both URL styles used in the project PDF work: /theatre-bookings and /theatrebookings
@RestController
@RequestMapping({"/api/v1/theatre-bookings", "/api/v1/theatrebookings"})
public class TheatreController {

    private final TheatreService service;

    public TheatreController(TheatreService service) {
        this.service = service;
    }

    // BookingAdd - POST -> 201
    @PostMapping
    public ResponseEntity<TheatreBookingDTO> bookingAdd(@Valid @RequestBody TheatreBookingDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addBooking(dto));
    }

    // BookingDisplay - GET -> 200
    @GetMapping
    public ResponseEntity<List<TheatreBookingDTO>> bookingDisplay() {
        return ResponseEntity.ok(service.getAllBookings());
    }

    // BookingGetById - GET -> 200
    @GetMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> bookingGetById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getBookingById(id));
    }

    // BookingUpdate - PUT -> 200
    @PutMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> bookingUpdate(@PathVariable Integer id,
                                                           @Valid @RequestBody TheatreBookingDTO dto) {
        return ResponseEntity.ok(service.updateBooking(id, dto));
    }

    // BookingCancel - DELETE -> 204
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> bookingCancel(@PathVariable Integer id) {
        service.cancelBooking(id);
        return ResponseEntity.noContent().build();
    }

    // Rep: Date - GET /reports/date?showDate=2026-12-01
    @GetMapping("/reports/date")
    public ResponseEntity<List<TheatreBookingDTO>> reportByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate) {
        return ResponseEntity.ok(service.reportByDate(showDate));
    }

    // Rep: Movie - GET /reports/movie?movieName=Kantara
    @GetMapping("/reports/movie")
    public ResponseEntity<List<TheatreBookingDTO>> reportByMovie(@RequestParam String movieName) {
        return ResponseEntity.ok(service.reportByMovie(movieName));
    }

    // Rep: Customer - GET /reports/customer?customerName=Asha
    @GetMapping("/reports/customer")
    public ResponseEntity<List<TheatreBookingDTO>> reportByCustomer(@RequestParam String customerName) {
        return ResponseEntity.ok(service.reportByCustomer(customerName));
    }

    // Extra: values for the movie and ticket-price drop-downs - GET /options
    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(service.options());
    }

    // Extra: dashboard numbers - GET /reports/summary
    @GetMapping("/reports/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        return ResponseEntity.ok(service.summary());
    }

    // Extra: seat map for one show - GET /seats?movieName=&showDate=&showTime=[&excludeId=]
    @GetMapping("/seats")
    public ResponseEntity<Map<String, Object>> seats(
            @RequestParam String movieName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate,
            @RequestParam String showTime,
            @RequestParam(required = false) Integer excludeId) {
        return ResponseEntity.ok(service.seatMap(movieName, showDate, showTime, excludeId));
    }

    // Extra: seats left for one show - GET /availability?movieName=&showDate=&showTime=[&excludeId=]
    @GetMapping("/availability")
    public ResponseEntity<Map<String, Object>> availability(
            @RequestParam String movieName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate,
            @RequestParam String showTime,
            @RequestParam(required = false) Integer excludeId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("totalSeats", service.totalSeats());
        body.put("seatsLeft", service.seatsLeft(movieName, showDate, showTime, excludeId));
        return ResponseEntity.ok(body);
    }
}
