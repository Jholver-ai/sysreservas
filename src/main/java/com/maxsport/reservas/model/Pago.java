package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entidad Pago — tabla: pagos
 *
 * Registra el pago asociado a una reserva.
 * Relación 1 a 1 con Reserva: una reserva tiene un solo pago.
 *
 * Relaciones:
 *   Pago  1 ──── 1  Reserva   (@OneToOne → FK id_reserva)
 */
@Entity
@Table(name = "pagos")
@Getter
@Setter
@NoArgsConstructor
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long idPago;

    /** Monto total del pago. BigDecimal para precisión monetaria. */
    @Column(name = "monto", nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    /**
     * Método de pago: YAPE, PLIN o EFECTIVO.
     * EnumType.STRING → almacena "YAPE", "PLIN", "EFECTIVO" en BD.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPago metodoPago;

    /**
     * Estado del pago: PENDIENTE, PAGADO, RECHAZADO, REEMBOLSADO.
     * EnumType.STRING → más legible y robusto que índices numéricos.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago", nullable = false, length = 20)
    private EstadoPago estadoPago = EstadoPago.PENDIENTE;

    /** Fecha y hora de registro del pago. */
    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    /**
     * Número de operación o referencia externa.
     * Para YAPE/PLIN: código de operación confirmado por el cliente.
     * Para EFECTIVO: número de recibo/boleta.
     */
    @Column(name = "numero_operacion", length = 80)
    private String numeroOperacion;

    /**
     * Observaciones del pago (ej: "Pago parcial", "Pago con vuelto").
     */
    @Column(name = "observaciones", length = 255)
    private String observaciones;

    /**
     * Reserva dueña de la relación 1:1.
     * Pago tiene la FK id_reserva → unique=true garantiza 1:1.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reserva", nullable = false, unique = true)
    private Reserva reserva;

    // Constructor de conveniencia usado al crear el pago inicial
    public Pago(BigDecimal monto, MetodoPago metodoPago, Reserva reserva) {
        this.monto      = monto;
        this.metodoPago = metodoPago;
        this.reserva    = reserva;
        this.estadoPago = EstadoPago.PENDIENTE;
        this.fechaPago  = LocalDateTime.now();
    }
}
