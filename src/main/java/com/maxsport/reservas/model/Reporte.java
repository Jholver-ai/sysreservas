package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entidad Reporte — tabla: reportes
 *
 * Registra los reportes generados por administradores.
 * Ej: reporte de reservas del mes, reporte de ingresos, etc.
 *
 * No tiene relaciones directas con otras entidades JPA;
 * su contenido puede referirse a datos agregados de la BD.
 */
@Entity
@Table(name = "reportes")
@Getter
@Setter
@NoArgsConstructor
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Long idReporte;

    /**
     * Fecha y hora en que se generó el reporte.
     */
    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    /**
     * Tipo de reporte.
     * Ej: "RESERVAS_MES", "INGRESOS_SEMANA", "CANCHAS_MAS_USADAS"
     */
    @Column(name = "tipo", nullable = false, length = 80)
    private String tipo;

    /**
     * Formato de exportación del reporte.
     * Ej: "PDF", "EXCEL", "HTML"
     */
    @Column(name = "formato", nullable = false, length = 20)
    private String formato;

    /**
     * Ruta o contenido del archivo generado (opcional).
     * TEXT permite almacenar rutas largas o contenido serializado.
     */
    @Column(name = "contenido", columnDefinition = "TEXT")
    private String contenido;

    /**
     * Usuario administrador que generó el reporte.
     * LAZY: solo se carga si se accede explícitamente.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    private Usuario generadoPor;

    // Constructor de conveniencia
    public Reporte(String tipo, String formato, Usuario generadoPor) {
        this.tipo         = tipo;
        this.formato      = formato;
        this.generadoPor  = generadoPor;
        this.fecha        = LocalDateTime.now();
    }
}
