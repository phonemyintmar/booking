package com.codigo.booking.business.booking;

import com.codigo.booking.dto.response.BookingResponse;
import com.codigo.booking.enums.BookingStatus;

import java.util.List;

public interface IBookingBusiness {

    BookingResponse bookClass(Long classScheduleId);

    BookingResponse waitlistClass(Long classScheduleId);

    BookingResponse cancelBooking(Long bookingId);

    BookingResponse checkIn(Long bookingId);

    List<BookingResponse> getUserBookings(Long userId);

    List<BookingResponse> getUserBookingsByStatus(Long userId, BookingStatus status);
}
