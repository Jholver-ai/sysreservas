package com.maxsport.reservas.dto;

import com.maxsport.reservas.model.EstadoReserva;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * ReservaDTO
 * ─────────────────────────────────────────────────────────────────────────
 * Objeto de transferencia de datos para el módulo de Reservas.
 *
 * Se usa en dos sentidos:
 *
 *  REQUEST (entrada) — datos que envía el formulario HTML:
 *    - idCancha, fecha, idHorario
 *
 *  RESPONSE (salida) — datos que se muestran en las vistas:
 *    - todos los campos para mostrar el detalle de una reserva
 *
 * Ventaja frente a exponer la entidad directamente:
 *   - No se exponen relaciones JPA al template (evita LazyInitializationException)
 *   - Se pueden combinar campos de varias entidades (Reserva + Cancha + Horario)
 *   - Las validaciones (@NotNull, @Future) se aplican antes de llegar al Service
 * ─────────────────────────────────────────────────────────────────────────
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReservaDTO {

    // ── Campos de RESPUESTA (salida hacia la vista) ──────────────────────

    /** ID de la reserva — null al crear, se llena tras guardar */
    private Long idReserva;

    /** Estado actual: PENDIENTE, CONFIRMADA, CANCELADA, COMPLETADA */
    private EstadoReserva estado;

    /** Fecha y hora exacta de inicio */
    private LocalDateTime fechaInicio;

    /** Fecha y hora exacta de fin */
    private LocalDateTime fechaFin;

    // Datos desnormalizados de la Cancha (para no cargar la entidad en la vista)
    private Long   idCancha;
    private String nombreCancha;
    private String tipoCancha;
    private BigDecimal precioHora;

    // Datos desnormalizados del Horario
    private Long      idHorario;
    private LocalDate fechaHorario;
    private LocalTime horaInicio;
    private LocalTime horaFin;

    // Datos desnormalizados del Usuario
    private Long   idUsuario;
    private String nombreUsuario;
    private String correoUsuario;

    // Monto calculado al crear la reserva (horas * precioHora)
    private BigDecimal montoTotal;

    // ── Campos de REQUEST (entrada desde el formulario) ──────────────────

    /**
     * ID de la cancha seleccionada.
     * @NotNull → el cliente debe seleccionar una cancha.
     */
    @NotNull(message = "Debe seleccionar una cancha")
    private Long idCanchaRequest;

    /**
     * Fecha seleccionada para la reserva.
     * @NotNull → campo obligatorio.
     * @Future  → no se puede reservar en el pasado.
     */
    @NotNull(message = "Debe seleccionar una fecha")
    @Future(message = "La fecha debe ser futura")
    private LocalDateTime fechaInicioRequest;

    /**
     * ID del bloque horario seleccionado.
     * @NotNull → debe seleccionar un horario disponible.
     */
    @NotNull(message = "Debe seleccionar un horario")
    private Long idHorarioRequest;
}
