package com.maxsport.reservas.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * RecursoNoEncontradoException
 * ─────────────────────────────────────────────────────────────────────────
 * Lanzada cuando no se encuentra un recurso en la base de datos:
 *   - Reserva con ID inexistente
 *   - Cancha con ID inexistente
 *   - Horario con ID inexistente
 *   - Usuario con correo inexistente
 *
 * @ResponseStatus(NOT_FOUND) → HTTP 404 si no se captura explícitamente.
 * ─────────────────────────────────────────────────────────────────────────
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class RecursoNoEncontradoException extends RuntimeException {

    private final String recurso;
    private final Long   id;

    public RecursoNoEncontradoException(String recurso, Long id) {
        super(String.format("%s con ID %d no fue encontrado", recurso, id));
        this.recurso = recurso;
        this.id      = id;
    }

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
        this.recurso = "Recurso";
        this.id      = null;
    }

    public String getRecurso() { return recurso; }
    public Long   getId()      { return id; }
}
