package com.axity.vehiclerental.exception;

/** Violación de una regla de negocio. Produce HTTP 409. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
