package com.mdshahriar.outfit;

/** Something the person can fix. The message is shown to them. */
class BadRequestException extends RuntimeException {
    BadRequestException(String message) {
        super(message);
    }
}
