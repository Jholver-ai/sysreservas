package com.maxsport.reservas.model;

/**
 * MetodoPago — Enum de métodos de pago soportados.
 *
 * Al almacenarlo con @Enumerated(EnumType.STRING) en la entidad Pago,
 * Hibernate guarda el nombre ("YAPE", "PLIN", "EFECTIVO") en lugar
 * de un índice numérico, lo que hace la BD más legible y robusta.
 *
 * YAPE y PLIN generan un QR con los datos de pago.
 * EFECTIVO se registra manualmente por el administrador.
 */
public enum MetodoPago {

    /** Pago por Yape (BCP) — genera QR con número y monto */
    YAPE("Yape", true),

    /** Pago por Plin (BBVA / Scotiabank / Interbank) — genera QR */
    PLIN("Plin", true),

    /** Pago en efectivo en el local — no genera QR */
    EFECTIVO("Efectivo", false);

    /** Nombre legible para mostrar en la UI */
    private final String etiqueta;

    /** Indica si este método genera un código QR */
    private final boolean generaQr;

    MetodoPago(String etiqueta, boolean generaQr) {
        this.etiqueta  = etiqueta;
        this.generaQr  = generaQr;
    }

    public String getEtiqueta()  { return etiqueta; }
    public boolean isGeneraQr() { return generaQr; }
}
