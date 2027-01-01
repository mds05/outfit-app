package com.mdshahriar.outfit;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Turns problems into a message the pages can show. */
@RestControllerAdvice
class ErrorMessages {

    record ErrorMessage(String message) {}

    @ExceptionHandler(BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorMessage badRequest(BadRequestException e) {
        return new ErrorMessage(e.getMessage());
    }

    @ExceptionHandler({BindException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorMessage unreadable() {
        return new ErrorMessage("Check the item's details and try again.");
    }

    @ExceptionHandler(ItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorMessage notFound(ItemNotFoundException e) {
        return new ErrorMessage(e.getMessage());
    }

    @ExceptionHandler(WeatherUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ErrorMessage noForecast(WeatherUnavailableException e) {
        return new ErrorMessage(e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    ErrorMessage tooBig() {
        return new ErrorMessage("That photo is too big. Choose one under 10 MB.");
    }
}
