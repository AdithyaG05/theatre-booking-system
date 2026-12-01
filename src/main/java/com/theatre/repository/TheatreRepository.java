package com.theatre.repository;

import com.theatre.entity.TheatreBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TheatreRepository extends JpaRepository<TheatreBooking, Integer> {

    List<TheatreBooking> findByShowDate(LocalDate showDate);

    List<TheatreBooking> findByMovieNameIgnoreCase(String movieName);

    List<TheatreBooking> findByCustomerNameIgnoreCase(String customerName);

    List<TheatreBooking> findByMovieNameIgnoreCaseAndShowDateAndShowTime(String movieName, LocalDate showDate, String showTime);

    /** Seats already booked for one show (movie + date + time), ignoring one booking id (used on update). */
    @Query("select coalesce(sum(b.seatsBooked), 0) from TheatreBooking b "
            + "where lower(b.movieName) = lower(:movie) and b.showDate = :date and b.showTime = :time "
            + "and b.bookingId <> :excludeId")
    Long sumSeatsForShow(@Param("movie") String movie,
                         @Param("date") LocalDate date,
                         @Param("time") String time,
                         @Param("excludeId") Integer excludeId);
}
