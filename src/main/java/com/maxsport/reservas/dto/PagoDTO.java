package com.maxsport.reservas.dto;

import com.maxsport.reservas.model.EstadoPago;
import com.maxsport.reservas.model.MetodoPago;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PagoDTO
 * ─────────────────────────────────────────────────────────────────────────
 * Objeto de transferencia de datos para el módulo de Pagos.
 *
 * Se usa en dos sentidos:
 *
 *  REQUEST (entrada del formulario):
 *    - idReserva      → reserva a pagar
 *    - metodoPago     → YAPE / PLIN / EFECTIVO (selección del cliente)
 *    - numeroOperacion → código de operación (opcional, para confirmar)
 *
 *  RESPONSE (datos para la vista y generación de QR):
 *    - todos los campos + qrBase64 (imagen PNG en Base64)
 *
 * El campo qrBase64 lleva el PNG del QR codificado en Base64
 * para incrustarlo directamente en el HTML:
 *   <img src="data:image/png;base64,{{qrBase64}}" />
 * ─────────────────────────────────────────────────────────────────────────
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoDTO {

    // ── Campos de RESPUESTA ──────────────────────────────────────────────

    private Long        idPago;
    private BigDecimal  monto;
    private MetodoPago  metodoPago;
    private EstadoPago  estadoPago;
    private LocalDateTime fechaPago;
    private String      numeroOperacion;
    private String      observaciones;

    // Datos de la reserva asociada (desnormalizados)
    private Long    idReserva;
    private String  codigoReserva;       // "RES-{idReserva}" — texto en el QR
    private String  nombreCancha;
    private String  nombreUsuario;
    private String  correoUsuario;

    /**
     * Imagen QR codificada en Base64 (PNG).
     * Se genera en QrService y se envía al template Thymeleaf.
     * En el HTML: <img th:src="'data:image/png;base64,' + ${pago.qrBase64}">
     */
    private String qrBase64;

    /**
     * Número de teléfono Yape/Plin mostrado en la pantalla de pago.
     * Viene de application.properties (pago.yape.numero / pago.plin.numero).
     */
    private String numeroDestino;

    // ── Campos de REQUEST ────────────────────────────────────────────────

    /** ID de la reserva a pagar — obligatorio */
    @NotNull(message = "La reserva es requerida")
    private Long idReservaRequest;

    /** Método de pago seleccionado — obligatorio */
    @NotNull(message = "Debe seleccionar un método de pago")
    private MetodoPago metodoPagoRequest;

    /** Código de operación (para confirmar pago por el admin) */
    private String numeroOperacionRequest;

    /** Observaciones adicionales */
    private String observacionesRequest;
}
