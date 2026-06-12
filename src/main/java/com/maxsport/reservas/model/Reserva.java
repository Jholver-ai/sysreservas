package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entidad Reserva — tabla: reservas
 *
 * Representa la reserva de una cancha por parte de un usuario
 * en un rango de fecha/hora determinado.
 *
 * Relaciones:
 *   Reserva  N ──── 1  Usuario   (@ManyToOne → FK id_usuario)
 *   Reserva  N ──── 1  Cancha    (@ManyToOne → FK id_cancha)
 *   Reserva  1 ──── 1  Pago      (@OneToOne  mappedBy="reserva")
 */
@Entity
@Table(
    name = "reservas",
    indexes = {
        @Index(name = "idx_reserva_usuario",  columnList = "id_usuario"),
        @Index(name = "idx_reserva_cancha",   columnList = "id_cancha"),
        @Index(name = "idx_reserva_estado",   columnList = "estado")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long idReserva;

    /**
     * Fecha y hora de inicio de la reserva.
     * LocalDateTime mapea a DATETIME en MySQL.
     */
    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    /**
     * Fecha y hora de fin de la reserva.
     */
    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fechaFin;

    /**
     * Estado actual de la reserva.
     * EnumType.STRING guarda el nombre del enum ("PENDIENTE", etc.)
     * en lugar del índice numérico (más robusto ante reordenamientos).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.PENDIENTE;

    /**
     * Usuario que realizó la reserva.
     * EAGER: se necesita el usuario frecuentemente al consultar reservas.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    /**
     * Cancha reservada.
     * EAGER: se necesita el nombre/tipo de cancha en los listados.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_cancha", nullable = false)
    private Cancha cancha;

    /**
     * Pago asociado a esta reserva (relación 1 a 1).
     * mappedBy="reserva" indica que Pago es el dueño de la FK.
     * cascade = ALL: el pago se crea/elimina con la reserva.
     * orphanRemoval: si se desasocia el pago, se elimina de BD.
     */
    @OneToOne(mappedBy = "reserva",
              cascade = CascadeType.ALL,
              orphanRemoval = true,
              fetch = FetchType.LAZY)
    private Pago pago;

    // Constructor de conveniencia
    public Reserva(LocalDateTime fechaInicio, LocalDateTime fechaFin,
                   Usuario usuario, Cancha cancha) {
        this.fechaInicio = fechaInicio;
        this.fechaFin    = fechaFin;
        this.usuario     = usuario;
        this.cancha      = cancha;
        this.estado      = EstadoReserva.PENDIENTE;
    }
}
