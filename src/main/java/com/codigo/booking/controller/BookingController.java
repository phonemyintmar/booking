package com.codigo.booking.controller;

import com.codigo.booking.business.booking.IBookingBusiness;
import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.request.BookingRequest;
import com.codigo.booking.dto.request.WaitlistRequest;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.BookingResponse;
import com.codigo.booking.enums.BookingStatus;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Booking", description = "Class booking, cancellation, waitlist, and check-in")
@SecurityRequirement(name = "Bearer Authentication")
public class BookingController {

        private final IBookingBusiness bookingBusiness;
        private final IUserBusiness userBusiness;

        @PostMapping
        @Operation(summary = "Book a class", description = "Book a class using credits from a matching country package. "
                        +
                        "If the class is full, a 409 error is returned. " +
                        "Use the waitlist endpoint if you want to join the waitlist.")
        public ResponseEntity<ApiResponse<BookingResponse>> bookClass(@Valid @RequestBody BookingRequest request) {
                BookingResponse response = bookingBusiness.bookClass(request.getClassScheduleId());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ResponseUtil.success("Class booked successfully", response));
        }

        @PostMapping("/waitlist")
        @Operation(summary = "Waitlist for a class", description = "Join the waitlist for a full class. Credits are deducted and "
                        +
                        "will be used when a slot becomes available.")
        public ResponseEntity<ApiResponse<BookingResponse>> waitlistClass(@Valid @RequestBody WaitlistRequest request) {
                BookingResponse response = bookingBusiness.waitlistClass(request.getClassScheduleId());
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ResponseUtil.success("Added to waitlist successfully", response));
        }

        @DeleteMapping("/{bookingId}")
        @Operation(summary = "Cancel a booking", description = "Cancel a booked or waitlisted class. " +
                        "Credits are refunded if cancelled >= 4 hours before class start time. " +
                        "Waitlisted credits are always refunded.")
        public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(@PathVariable Long bookingId) {
                BookingResponse response = bookingBusiness.cancelBooking(bookingId);
                return ResponseEntity.ok(ResponseUtil.success("Booking cancelled", response));
        }

        @PostMapping("/{bookingId}/check-in")
        @Operation(summary = "Check in to a class", description = "Check in to a booked class. Available 15 minutes before class starts.")
        public ResponseEntity<ApiResponse<BookingResponse>> checkIn(@PathVariable Long bookingId) {
                BookingResponse response = bookingBusiness.checkIn(bookingId);
                return ResponseEntity.ok(ResponseUtil.success("Checked in successfully", response));
        }

        @GetMapping
        @Operation(summary = "Get my bookings", description = "Get all bookings for the current user.")
        public ResponseEntity<ApiResponse<List<BookingResponse>>> getMyBookings(
                        @RequestParam(required = false) BookingStatus status) {
                Long userId = userBusiness.getCurrentUserId();
                List<BookingResponse> bookings;
                if (status != null) {
                        bookings = bookingBusiness.getUserBookingsByStatus(userId, status);
                } else {
                        bookings = bookingBusiness.getUserBookings(userId);
                }
                return ResponseEntity.ok(ResponseUtil.success(bookings));
        }
}
