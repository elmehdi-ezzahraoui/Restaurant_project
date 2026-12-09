package org.example.order.exception;

/**
 * Commande refusee (plat inexistant ou indisponible, transition de statut interdite...). Renvoie 400.
 */
public class InvalidOrderException extends RuntimeException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
