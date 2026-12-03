package org.example.menu.exception;

public class MenuItemNotFoundException extends RuntimeException {

    public MenuItemNotFoundException(Long id) {
        super("Menu item with id " + id + " was not found");
    }
}
