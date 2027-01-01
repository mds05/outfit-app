package com.mdshahriar.outfit;

class WeatherUnavailableException extends RuntimeException {
    WeatherUnavailableException(Throwable cause) {
        super("The forecast isn't available. Type in the weather instead.", cause);
    }
}
