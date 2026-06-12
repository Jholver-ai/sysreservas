package com.maxsport.reservas.service;

import com.maxsport.reservas.dto.ReservaDTO;
import com.maxsport.reservas.model.EstadoReserva;

import java.time.LocalDate;
import java.util.List;

/**
 * ReservaService — Contrato de la capa de negocio para Reservas.
 * ─────────────────────────────────────────────────────────────────────────
 * Define QUÉ puede hacerse con las reservas, sin exponer el CÓMO.
 *
 * Beneficios de separar interfaz e implementación:
 *  - Los controladores dependen de esta abstracción, no de la clase concreta
 *  - Se puede cambiar la implementación sin tocar los controladores
 *  - Facilita los tests unitarios con mocks (Mockito)
 *
 * OPERACIONES DISPONIBLES:
 *
 *  CLIENTE:
 *   - listarCanchasDisponibles()   → ver catálogo
 *   - buscarHorariosLibres()       → ver slots disponibles de una cancha
 *   - crearReserva()               → reservar un horario
 *   - cancelarReserva()            → cancelar (solo si es propia y está PENDIENTE)
 *   - listarMisReservas()          → historial del cliente
 *
 *  ADMINISTRADOR:
 *   - listarTodasLasReservas()     → vista completa del sistema
 *   - confirmarReserva()           → PENDIENTE → CONFIRMADA
 *   - cambiarEstadoReserva()       → cualquier transición de estado
 *   - buscarReservaPorId()         → detalle de una reserva
 * ─────────────────────────────────────────────────────────────────────────
 */
public interface ReservaService {

    // ── CLIENTE ──────────────────────────────────────────────────────────

    /**
     * Retorna las canchas activas disponibles para reservar.
     * Se muestran en el catálogo público (/reserva/canchas).
     *
     * @return lista de ReservaDTO con datos de cada cancha activa
     */
    List<ReservaDTO> listarCanchasDisponibles();

    /**
     * Retorna los bloques horarios disponibles (disponible=true)
     * de una cancha específica en una fecha dada.
     *
     * @param idCancha ID de la cancha a consultar
     * @param fecha    fecha para la que se buscan horarios
     * @return lista de ReservaDTO con los slots libres
     */
    List<ReservaDTO> buscarHorariosLibres(Long idCancha, LocalDate fecha);

    /**
     * Crea una nueva reserva tras validar:
     *   1. La cancha existe y está activa
     *   2. El horario existe y está disponible
     *   3. No existe ya una reserva activa para esa cancha/fecha/horario
     *
     * Si todo es válido:
     *   - Persiste la Reserva con estado PENDIENTE
     *   - Marca el Horario como disponible=false
     *
     * @param dto       datos del formulario de reserva (validados con @Valid)
     * @param correoUsuario correo del usuario autenticado (desde SecurityContext)
     * @return ReservaDTO con todos los datos de la reserva creada
     */
    ReservaDTO crearReserva(ReservaDTO dto, String correoUsuario);

    /**
     * Cancela una reserva del cliente autenticado.
     *
     * Validaciones:
     *   - La reserva pertenece al usuario que la solicita
     *   - El estado actual es PENDIENTE o CONFIRMADA (no COMPLETADA)
     *
     * Efectos:
     *   - Cambia estado → CANCELADA
     *   - Libera el horario (disponible=true)
     *
     * @param idReserva      ID de la reserva a cancelar
     * @param correoUsuario  correo del usuario autenticado
     */
    void cancelarReserva(Long idReserva, String correoUsuario);

    /**
     * Retorna todas las reservas del usuario autenticado,
     * ordenadas por fecha descendente.
     *
     * @param correoUsuario correo del usuario autenticado
     * @return lista de ReservaDTO del usuario
     */
    List<ReservaDTO> listarMisReservas(String correoUsuario);

    /**
     * Retorna el detalle completo de una reserva por su ID.
     * El cliente solo puede ver sus propias reservas.
     *
     * @param idReserva ID de la reserva
     * @param correoUsuario correo del usuario autenticado
     * @return ReservaDTO con todos los datos
     */
    ReservaDTO obtenerDetalle(Long idReserva, String correoUsuario);

    // ── ADMINISTRADOR ─────────────────────────────────────────────────────

    /**
     * Retorna todas las reservas del sistema.
     * Solo accesible para ROLE_ADMIN.
     *
     * @return lista completa de ReservaDTO
     */
    List<ReservaDTO> listarTodasLasReservas();

    /**
     * Retorna todas las reservas filtradas por estado.
     *
     * @param estado estado a filtrar (PENDIENTE, CONFIRMADA, etc.)
     * @return lista de ReservaDTO con ese estado
     */
    List<ReservaDTO> listarReservasPorEstado(EstadoReserva estado);

    /**
     * Confirma una reserva pendiente.
     * Transición: PENDIENTE → CONFIRMADA
     *
     * @param idReserva ID de la reserva a confirmar
     * @return ReservaDTO actualizado
     */
    ReservaDTO confirmarReserva(Long idReserva);

    /**
     * Cambia el estado de una reserva a cualquier estado válido.
     * Uso exclusivo del administrador.
     *
     * Valida las transiciones permitidas:
     *   PENDIENTE   → CONFIRMADA | CANCELADA
     *   CONFIRMADA  → COMPLETADA | CANCELADA
     *   COMPLETADA  → (sin cambios permitidos)
     *   CANCELADA   → (sin cambios permitidos)
     *
     * @param idReserva  ID de la reserva
     * @param nuevoEstado nuevo estado a aplicar
     * @return ReservaDTO actualizado
     */
    ReservaDTO cambiarEstadoReserva(Long idReserva, EstadoReserva nuevoEstado);

    /**
     * Retorna el detalle de cualquier reserva (sin restricción de usuario).
     * Solo para administradores.
     *
     * @param idReserva ID de la reserva
     * @return ReservaDTO con todos los datos
     */
    ReservaDTO obtenerDetallePorAdmin(Long idReserva);
}
