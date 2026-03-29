package com.codigo.booking.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class BookingFullException extends RuntimeException {

    public BookingFullException(String message) {
        super(message);
    }
}
