package com.maxsport.reservas.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * ReservaException
 * ─────────────────────────────────────────────────────────────────────────
 * Excepción de negocio lanzada cuando una operación de reserva viola
 * las reglas del sistema:
 *   - Intento de doble reserva (misma cancha, fecha, horario)
 *   - Horario no disponible
 *   - Transición de estado inválida (ej: confirmar una cancelada)
 *   - Cancelar una reserva ya completada
 *
 * @ResponseStatus(CONFLICT) → si no se captura en el ControllerAdvice,
 * Spring MVC devuelve HTTP 409 automáticamente.
 * ─────────────────────────────────────────────────────────────────────────
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ReservaException extends RuntimeException {

    private final String codigoError;

    public ReservaException(String mensaje) {
        super(mensaje);
        this.codigoError = "RESERVA_ERROR";
    }

    public ReservaException(String codigoError, String mensaje) {
        super(mensaje);
        this.codigoError = codigoError;
    }

    public String getCodigoError() {
        return codigoError;
    }
}
