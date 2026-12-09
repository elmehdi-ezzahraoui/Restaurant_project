package org.example.order.exception;

public class MenuServiceUnavailableException extends RuntimeException {

    public MenuServiceUnavailableException(Throwable cause) {
        super("menu-service is unavailable, please retry later", cause);
    }
}
