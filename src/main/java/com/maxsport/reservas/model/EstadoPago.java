package com.maxsport.reservas.model;

/**
 * EstadoPago — Ciclo de vida de un pago.
 *
 * Flujo normal:
 *   PENDIENTE → PAGADO
 *   PENDIENTE → RECHAZADO
 *   PAGADO    → REEMBOLSADO (si se cancela después de pagar)
 */
public enum EstadoPago {

    /** Pago registrado pero aún no confirmado */
    PENDIENTE,

    /** Pago confirmado por el administrador o el sistema */
    PAGADO,

    /** Pago no procesado / rechazado */
    RECHAZADO,

    /** Pago devuelto al cliente (cancelación post-pago) */
    REEMBOLSADO
}
