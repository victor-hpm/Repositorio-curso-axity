package com.axity.vehiclerental.exception;

/** Credenciales inválidas. Produce HTTP 401 sin revelar si el usuario existe. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Usuario o contraseña incorrectos");
    }
}
