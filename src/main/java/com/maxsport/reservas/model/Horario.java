package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Entidad Horario — tabla: horarios
 *
 * Representa un bloque de tiempo disponible para una cancha
 * en una fecha específica.
 *
 * Relaciones:
 *   Horario  N ──── 1  Cancha   (@ManyToOne → FK id_cancha)
 */
@Entity
@Table(
    name = "horarios",
    // Índice para acelerar búsquedas por cancha + fecha
    indexes = {
        @Index(name = "idx_horario_cancha_fecha", columnList = "id_cancha, fecha")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Horario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_horario")
    private Long idHorario;

    /**
     * Fecha del bloque horario.
     * LocalDate mapea a DATE en MySQL (sin hora).
     */
    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    /**
     * Hora de inicio del bloque.
     * LocalTime mapea a TIME en MySQL. Ej: 08:00
     */
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    /**
     * Hora de fin del bloque.
     * LocalTime mapea a TIME en MySQL. Ej: 09:00
     */
    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    /**
     * Indica si el bloque aún está disponible para reservar.
     * Se pone en false cuando se crea una reserva sobre este horario.
     */
    @Column(name = "disponible", nullable = false, columnDefinition = "TINYINT(1) DEFAULT 1")
    private Boolean disponible = true;

    /**
     * Cancha a la que pertenece este horario.
     * @ManyToOne: muchos horarios pertenecen a una cancha.
     * LAZY: no cargar la cancha completa al listar horarios.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cancha", nullable = false)
    private Cancha cancha;

    // Constructor de conveniencia
    public Horario(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Cancha cancha) {
        this.fecha      = fecha;
        this.horaInicio = horaInicio;
        this.horaFin    = horaFin;
        this.cancha     = cancha;
        this.disponible = true;
    }
}
