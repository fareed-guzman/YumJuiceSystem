package com.yumjuice.exceptions;

/**
 * Error de validación o de regla de negocio. El código identifica la regla
 * (p. ej. "RN-01", "ID-DUPLICADO") y el mensaje es el texto para la gerente.
 * Es no verificada para que la interfaz la capture con un solo try/catch.
 */
public class ReglaNegocioException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String codigo;

    public ReglaNegocioException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
