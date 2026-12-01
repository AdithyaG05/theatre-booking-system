package com.theatre.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "TheatreBookings")
public class TheatreBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BookingID")
    private Integer bookingId;

    @NotBlank
    @Column(name = "CustomerName", nullable = false, length = 100)
    private String customerName;

    @NotBlank
    @Column(name = "MovieName", nullable = false, length = 100)
    private String movieName;

    @NotNull
    @Column(name = "ShowDate", nullable = false)
    private LocalDate showDate;

    @NotBlank
    @Column(name = "ShowTime", nullable = false, length = 20)
    private String showTime;

    @NotNull
    @Min(1)
    @Column(name = "SeatsBooked", nullable = false)
    private Integer seatsBooked;

    @NotNull
    @DecimalMin("0.01")
    @Column(name = "TotalAmount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** Comma-separated seat labels such as "A1,A2,A3" (optional). */
    @Size(max = 255)
    @Column(name = "SeatNumbers", length = 255)
    private String seatNumbers;

    public TheatreBooking() {}

    public String getSeatNumbers() { return seatNumbers; }
    public void setSeatNumbers(String seatNumbers) { this.seatNumbers = seatNumbers; }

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
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
}
