package com.theatre.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class TheatreBookingDTO {

    private Integer bookingId;

    @NotBlank(message = "Customer name is required")
    @Pattern(regexp = "^[A-Za-z ]+$", message = "Customer name can contain only letters (capital and small) and spaces")
    @Size(max = 100, message = "Customer name must be at most 100 characters")
    private String customerName;

    @NotBlank(message = "Movie name is required")
    @Size(max = 100, message = "Movie name must be at most 100 characters")
    private String movieName;

    @NotNull(message = "Show date is required (yyyy-MM-dd)")
    private LocalDate showDate;

    @NotBlank(message = "Show time is required (HH:mm)")
    private String showTime;

    @NotNull(message = "Seats booked is required")
    @Min(value = 1, message = "Seats booked must be greater than 0")
    @Max(value = 100, message = "A single booking can have at most 100 seats")
    private Integer seatsBooked;

    /**
     * Price of one ticket. Optional: when seat numbers are chosen the server prices each seat
     * by its class (row) and ignores this value. Only count-only bookings (no seat numbers)
     * need it, where TotalAmount = SeatsBooked x UnitPrice.
     */
    @DecimalMin(value = "0.01", message = "Ticket price must be greater than 0")
    private BigDecimal unitPrice;

    /** Calculated by the server: seatsBooked x unitPrice. */
    private BigDecimal totalAmount;

    /** Optional seat labels such as "A1,A2,A3". When given, the count must equal seatsBooked. */
    @Size(max = 255, message = "Seat numbers are too long")
    private String seatNumbers;

    /** Read-only ticket reference, e.g. TKT00012. */
    private String bookingRef;

    public TheatreBookingDTO() {}

    public String getSeatNumbers() { return seatNumbers; }
    public void setSeatNumbers(String seatNumbers) { this.seatNumbers = seatNumbers; }
    public String getBookingRef() { return bookingRef; }
    public void setBookingRef(String bookingRef) { this.bookingRef = bookingRef; }

    public Integer getBookingId() { return bookingId; }
    public void setBookingId(Integer bookingId) { this.bookingId = bookingId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getMovieName() { return movieName; }
    public void setMovieName(String movieName) { this.movieName = movieName; }
    public LocalDate getShowDate() { return showDate; }
    public void setShowDate(LocalDate showDate) { this.showDate = showDate; }
    public String getShowTime() { return showTime; }
    public void setShowTime(String showTime) { this.showTime = showTime; }
    public Integer getSeatsBooked() { return seatsBooked; }
    public void setSeatsBooked(Integer seatsBooked) { this.seatsBooked = seatsBooked; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
}
