package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad Cancha — tabla: canchas
 *
 * Representa las canchas deportivas disponibles para reservar.
 *
 * Relaciones:
 *   Cancha  1 ──── N  Horario   (@OneToMany mappedBy="cancha")
 *   Cancha  1 ──── N  Reserva   (@OneToMany mappedBy="cancha")
 */
@Entity
@Table(name = "canchas")
@Getter
@Setter
@NoArgsConstructor
public class Cancha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cancha")
    private Long idCancha;

    /** Nombre descriptivo. Ej: "Cancha Fútbol 11 - A" */
    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    /**
     * Tipo de deporte. Ej: "FUTBOL", "TENNIS", "BASQUET", "VOLLEYBALL"
     * length=50 es suficiente para los tipos de deporte.
     */
    @Column(name = "tipo", nullable = false, length = 50)
    private String tipo;

    /**
     * Precio por hora de uso.
     * BigDecimal es el tipo correcto para valores monetarios
     * (evita problemas de precisión de float/double).
     * precision=10, scale=2 → hasta 99,999,999.99
     */
    @Column(name = "precio_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioHora;

    /** Indica si la cancha está disponible para reservar */
    @Column(name = "activo", nullable = false, columnDefinition = "TINYINT(1) DEFAULT 1")
    private Boolean activo = true;

    /**
     * Horarios configurados para esta cancha.
     * cascade = ALL: los horarios se crean/eliminan con la cancha.
     */
    @OneToMany(mappedBy = "cancha",
               cascade = CascadeType.ALL,
               orphanRemoval = true,
               fetch = FetchType.LAZY)
    private List<Horario> horarios = new ArrayList<>();

    /**
     * Reservas realizadas sobre esta cancha.
     * No se usa cascade aquí para evitar eliminaciones accidentales.
     */
    @OneToMany(mappedBy = "cancha",
               fetch = FetchType.LAZY)
    private List<Reserva> reservas = new ArrayList<>();

    // Constructor de conveniencia
    public Cancha(String nombre, String tipo, BigDecimal precioHora) {
        this.nombre    = nombre;
        this.tipo      = tipo;
        this.precioHora = precioHora;
        this.activo    = true;
    }
}
