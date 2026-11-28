package com.agroalert.sie.excepcion;

public class TransicionInvalidaException extends ReglaNegocioException {

    public TransicionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
