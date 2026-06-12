package com.maxsport.reservas.model;

/**
 * Enum EstadoReserva
 *
 * Define los posibles estados del ciclo de vida de una reserva.
 * Al usar @Enumerated(EnumType.STRING) en Reserva.java, Hibernate
 * almacena el nombre del enum como texto en la BD (más legible que índices).
 *
 * Flujo típico:
 *   PENDIENTE → CONFIRMADA → COMPLETADA
 *   PENDIENTE → CANCELADA
 *   CONFIRMADA → CANCELADA
 */
public enum EstadoReserva {

    /** Reserva creada pero aún sin confirmación de pago */
    PENDIENTE,

    /** Pago recibido, reserva confirmada */
    CONFIRMADA,

    /** La sesión de juego ya ocurrió */
    COMPLETADA,

    /** Reserva anulada por el cliente o el administrador */
    CANCELADA
}
