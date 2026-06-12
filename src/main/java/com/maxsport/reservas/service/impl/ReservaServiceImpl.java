package com.maxsport.reservas.service.impl;

import com.maxsport.reservas.dto.ReservaDTO;
import com.maxsport.reservas.exception.RecursoNoEncontradoException;
import com.maxsport.reservas.exception.ReservaException;
import com.maxsport.reservas.model.*;
import com.maxsport.reservas.repository.*;
import com.maxsport.reservas.service.ReservaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ReservaServiceImpl
 * ─────────────────────────────────────────────────────────────────────────
 * Implementación de la lógica de negocio del módulo de Reservas.
 *
 * @Service → Spring lo registra como bean de servicio
 * @Transactional → cada método público se ejecuta en una transacción.
 *   Si lanza una RuntimeException, Hibernate hace rollback automático.
 *   readOnly=true en lecturas → optimización: Hibernate no rastrea cambios.
 *
 * RESPONSABILIDADES:
 *  - Validar reglas de negocio ANTES de persistir
 *  - Coordinar operaciones entre múltiples repositorios
 *  - Convertir entidades ↔ DTOs (mapeo manual para máximo control)
 *  - Gestionar el ciclo de vida del horario al reservar/cancelar
 * ─────────────────────────────────────────────────────────────────────────
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReservaServiceImpl implements ReservaService {

    private final ReservaRepository  reservaRepository;
    private final CanchaRepository   canchaRepository;
    private final HorarioRepository  horarioRepository;
    private final UsuarioRepository  usuarioRepository;

    // ════════════════════════════════════════════════════════════════════
    // OPERACIONES DEL CLIENTE
    // ════════════════════════════════════════════════════════════════════

    /**
     * Lista todas las canchas activas para el catálogo.
     * readOnly=true → solo lectura, mejor rendimiento.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDTO> listarCanchasDisponibles() {
        log.debug("Listando canchas disponibles");

        return canchaRepository.findByActivoTrue()
                .stream()
                .map(this::mapearCanchaADto)
                .collect(Collectors.toList());
    }

    /**
     * Busca horarios libres de una cancha en una fecha específica.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDTO> buscarHorariosLibres(Long idCancha, LocalDate fecha) {
        log.debug("Buscando horarios libres — cancha: {}, fecha: {}", idCancha, fecha);

        Cancha cancha = obtenerCanchaActiva(idCancha);

        return horarioRepository
                .findByCanchaAndFechaAndDisponibleTrueOrderByHoraInicio(cancha, fecha)
                .stream()
                .map(h -> mapearHorarioADto(h, cancha))
                .collect(Collectors.toList());
    }

    /**
     * Crea una nueva reserva con validación de conflictos.
     *
     * FLUJO COMPLETO:
     *  1. Cargar cancha y validar que esté activa
     *  2. Cargar horario y validar que esté disponible
     *  3. Verificar que no exista reserva activa en ese slot (antioverbooking)
     *  4. Guardar la Reserva con estado PENDIENTE
     *  5. Marcar el Horario como no disponible (bloquear el slot)
     *
     * @Transactional sin readOnly → garantiza que los pasos 4 y 5
     * sean atómicos. Si falla el paso 5, el paso 4 hace rollback.
     */
    @Override
    @Transactional
    public ReservaDTO crearReserva(ReservaDTO dto, String correoUsuario) {
        log.info("Creando reserva — usuario: {}, cancha: {}, horario: {}",
                correoUsuario, dto.getIdCanchaRequest(), dto.getIdHorarioRequest());

        // ── Paso 1: Cargar y validar cancha ──────────────────────────────
        Cancha cancha = obtenerCanchaActiva(dto.getIdCanchaRequest());

        // ── Paso 2: Cargar y validar horario ─────────────────────────────
        Horario horario = horarioRepository.findById(dto.getIdHorarioRequest())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Horario", dto.getIdHorarioRequest()));

        // Verificar que el horario pertenece a la cancha solicitada
        if (!horario.getCancha().getIdCancha().equals(cancha.getIdCancha())) {
            throw new ReservaException("HORARIO_CANCHA_INVALIDO",
                    "El horario no corresponde a la cancha seleccionada");
        }

        // ── Paso 3: Verificar disponibilidad del horario ─────────────────
        if (!horario.getDisponible()) {
            throw new ReservaException("HORARIO_NO_DISPONIBLE",
                    "El horario seleccionado ya no está disponible. " +
                    "Por favor, elige otro horario.");
        }

        // ── Paso 4: Verificar conflicto de reserva en BD ─────────────────
        // Construir el rango de la nueva reserva desde el horario
        var fechaInicio = horario.getFecha().atTime(horario.getHoraInicio());
        var fechaFin    = horario.getFecha().atTime(horario.getHoraFin());

        boolean hayConflicto = reservaRepository.existeConflicto(
                cancha, fechaInicio, fechaFin);

        if (hayConflicto) {
            throw new ReservaException("DOBLE_RESERVA",
                    "Ya existe una reserva activa para esa cancha en ese horario. " +
                    "Por favor, selecciona otro horario.");
        }

        // ── Paso 5: Cargar usuario autenticado ───────────────────────────
        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Usuario con correo " + correoUsuario + " no encontrado"));

        // ── Paso 6: Crear y persistir la reserva ─────────────────────────
        Reserva reserva = new Reserva(fechaInicio, fechaFin, usuario, cancha);
        Reserva reservaGuardada = reservaRepository.save(reserva);

        // ── Paso 7: Bloquear el horario (operación atómica con el paso 6) ─
        horarioRepository.marcarComoNoDisponible(horario.getIdHorario());

        log.info("Reserva creada exitosamente — ID: {}, estado: {}",
                reservaGuardada.getIdReserva(), reservaGuardada.getEstado());

        return mapearReservaADto(reservaGuardada, horario);
    }

    /**
     * Cancela una reserva del cliente autenticado.
     *
     * VALIDACIONES DE SEGURIDAD:
     *  - La reserva debe pertenecer al usuario que cancela (no cancelar las de otro)
     *  - Solo se puede cancelar si está PENDIENTE o CONFIRMADA
     */
    @Override
    @Transactional
    public void cancelarReserva(Long idReserva, String correoUsuario) {
        log.info("Cancelando reserva {} por usuario: {}", idReserva, correoUsuario);

        Reserva reserva = obtenerReservaPorId(idReserva);

        // ── Validar que la reserva pertenece al usuario ───────────────────
        if (!reserva.getUsuario().getCorreo().equals(correoUsuario)) {
            throw new ReservaException("RESERVA_AJENA",
                    "No tienes permiso para cancelar esta reserva");
        }

        // ── Validar que el estado permite cancelación ─────────────────────
        validarCancelacionPermitida(reserva);

        // ── Cambiar estado y liberar horario ──────────────────────────────
        reserva.setEstado(EstadoReserva.CANCELADA);
        reservaRepository.save(reserva);

        liberarHorarioDeLaReserva(reserva);

        log.info("Reserva {} cancelada exitosamente", idReserva);
    }

    /**
     * Lista las reservas del cliente autenticado ordenadas por fecha descendente.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDTO> listarMisReservas(String correoUsuario) {
        log.debug("Listando reservas de usuario: {}", correoUsuario);

        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Usuario con correo " + correoUsuario + " no encontrado"));

        return reservaRepository.findByUsuarioOrderByFechaInicioDesc(usuario)
                .stream()
                .map(r -> mapearReservaADto(r, null))
                .collect(Collectors.toList());
    }

    /**
     * Retorna el detalle de una reserva verificando que pertenezca al usuario.
     */
    @Override
    @Transactional(readOnly = true)
    public ReservaDTO obtenerDetalle(Long idReserva, String correoUsuario) {
        Reserva reserva = obtenerReservaPorId(idReserva);

        if (!reserva.getUsuario().getCorreo().equals(correoUsuario)) {
            throw new ReservaException("RESERVA_AJENA",
                    "No tienes permiso para ver esta reserva");
        }
        return mapearReservaADto(reserva, null);
    }

    // ════════════════════════════════════════════════════════════════════
    // OPERACIONES DEL ADMINISTRADOR
    // ════════════════════════════════════════════════════════════════════

    /**
     * Lista todas las reservas del sistema (solo admin).
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDTO> listarTodasLasReservas() {
        log.debug("Admin: listando todas las reservas");

        return reservaRepository.findAll()
                .stream()
                .map(r -> mapearReservaADto(r, null))
                .collect(Collectors.toList());
    }

    /**
     * Lista reservas filtradas por estado.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ReservaDTO> listarReservasPorEstado(EstadoReserva estado) {
        return reservaRepository.findByEstadoOrderByFechaInicioDesc(estado)
                .stream()
                .map(r -> mapearReservaADto(r, null))
                .collect(Collectors.toList());
    }

    /**
     * Confirma una reserva: PENDIENTE → CONFIRMADA.
     */
    @Override
    @Transactional
    public ReservaDTO confirmarReserva(Long idReserva) {
        log.info("Admin: confirmando reserva {}", idReserva);

        Reserva reserva = obtenerReservaPorId(idReserva);

        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new ReservaException("ESTADO_INVALIDO",
                    String.format("No se puede confirmar una reserva en estado %s. " +
                                  "Solo se pueden confirmar reservas PENDIENTES.",
                                  reserva.getEstado()));
        }

        reserva.setEstado(EstadoReserva.CONFIRMADA);
        Reserva actualizada = reservaRepository.save(reserva);

        log.info("Reserva {} confirmada", idReserva);
        return mapearReservaADto(actualizada, null);
    }

    /**
     * Cambia el estado de una reserva con validación de transiciones permitidas.
     *
     * MATRIZ DE TRANSICIONES VÁLIDAS:
     * ┌─────────────┬───────────────────────────────────┐
     * │ Estado Actual│ Estados permitidos                │
     * ├─────────────┼───────────────────────────────────┤
     * │ PENDIENTE   │ CONFIRMADA, CANCELADA              │
     * │ CONFIRMADA  │ COMPLETADA, CANCELADA              │
     * │ COMPLETADA  │ (ninguno — estado final)           │
     * │ CANCELADA   │ (ninguno — estado final)           │
     * └─────────────┴───────────────────────────────────┘
     */
    @Override
    @Transactional
    public ReservaDTO cambiarEstadoReserva(Long idReserva, EstadoReserva nuevoEstado) {
        log.info("Admin: cambiando estado reserva {} → {}", idReserva, nuevoEstado);

        Reserva reserva = obtenerReservaPorId(idReserva);
        EstadoReserva estadoActual = reserva.getEstado();

        // Validar transición
        validarTransicionEstado(estadoActual, nuevoEstado);

        // Si se cancela desde CONFIRMADA, liberar el horario
        if (nuevoEstado == EstadoReserva.CANCELADA) {
            liberarHorarioDeLaReserva(reserva);
        }

        reserva.setEstado(nuevoEstado);
        Reserva actualizada = reservaRepository.save(reserva);

        log.info("Reserva {} cambió de {} a {}", idReserva, estadoActual, nuevoEstado);
        return mapearReservaADto(actualizada, null);
    }

    /**
     * Retorna el detalle de cualquier reserva sin restricción de usuario.
     */
    @Override
    @Transactional(readOnly = true)
    public ReservaDTO obtenerDetallePorAdmin(Long idReserva) {
        return mapearReservaADto(obtenerReservaPorId(idReserva), null);
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — VALIDACIONES
    // ════════════════════════════════════════════════════════════════════

    /**
     * Obtiene una cancha por ID y valida que esté activa.
     */
    private Cancha obtenerCanchaActiva(Long idCancha) {
        Cancha cancha = canchaRepository.findById(idCancha)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cancha", idCancha));

        if (!cancha.getActivo()) {
            throw new ReservaException("CANCHA_INACTIVA",
                    "La cancha seleccionada no está disponible para reservas");
        }
        return cancha;
    }

    /**
     * Obtiene una reserva por ID o lanza excepción.
     */
    private Reserva obtenerReservaPorId(Long idReserva) {
        return reservaRepository.findById(idReserva)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva", idReserva));
    }

    /**
     * Valida que el estado actual de la reserva permita cancelarla.
     */
    private void validarCancelacionPermitida(Reserva reserva) {
        EstadoReserva estado = reserva.getEstado();

        if (estado == EstadoReserva.COMPLETADA) {
            throw new ReservaException("CANCELACION_NO_PERMITIDA",
                    "No se puede cancelar una reserva que ya fue completada");
        }
        if (estado == EstadoReserva.CANCELADA) {
            throw new ReservaException("YA_CANCELADA",
                    "Esta reserva ya fue cancelada anteriormente");
        }
    }

    /**
     * Valida que la transición de estado sea permitida.
     */
    private void validarTransicionEstado(EstadoReserva actual, EstadoReserva nuevo) {
        boolean transicionValida = switch (actual) {
            case PENDIENTE  -> nuevo == EstadoReserva.CONFIRMADA ||
                               nuevo == EstadoReserva.CANCELADA;
            case CONFIRMADA -> nuevo == EstadoReserva.COMPLETADA ||
                               nuevo == EstadoReserva.CANCELADA;
            case COMPLETADA, CANCELADA -> false; // estados finales
        };

        if (!transicionValida) {
            throw new ReservaException("TRANSICION_INVALIDA",
                    String.format("No se puede cambiar el estado de %s a %s", actual, nuevo));
        }
    }

    /**
     * Busca el horario correspondiente a la reserva y lo libera.
     * Se llama al cancelar una reserva para desbloquear el slot.
     */
    private void liberarHorarioDeLaReserva(Reserva reserva) {
        // Buscar el horario por cancha + fecha + hora que coincida con la reserva
        LocalDate fecha = reserva.getFechaInicio().toLocalDate();

        horarioRepository
                .findByCanchaAndFechaOrderByHoraInicio(reserva.getCancha(), fecha)
                .stream()
                .filter(h -> h.getHoraInicio().equals(
                        reserva.getFechaInicio().toLocalTime()))
                .findFirst()
                .ifPresent(h -> {
                    horarioRepository.marcarComoDisponible(h.getIdHorario());
                    log.debug("Horario {} liberado", h.getIdHorario());
                });
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — MAPEO ENTIDAD → DTO
    // ════════════════════════════════════════════════════════════════════

    /**
     * Convierte una entidad Reserva a ReservaDTO.
     * Se desnormalizan los datos de Cancha, Usuario y Horario
     * para que la vista no necesite acceder a relaciones JPA directamente.
     *
     * @param reserva  entidad a convertir
     * @param horario  horario asociado (puede ser null → se omiten los campos de horario)
     */
    private ReservaDTO mapearReservaADto(Reserva reserva, Horario horario) {
        ReservaDTO dto = ReservaDTO.builder()
                .idReserva(reserva.getIdReserva())
                .estado(reserva.getEstado())
                .fechaInicio(reserva.getFechaInicio())
                .fechaFin(reserva.getFechaFin())
                // Datos de la cancha
                .idCancha(reserva.getCancha().getIdCancha())
                .nombreCancha(reserva.getCancha().getNombre())
                .tipoCancha(reserva.getCancha().getTipo())
                .precioHora(reserva.getCancha().getPrecioHora())
                // Datos del usuario
                .idUsuario(reserva.getUsuario().getIdUsuario())
                .nombreUsuario(reserva.getUsuario().getNombre())
                .correoUsuario(reserva.getUsuario().getCorreo())
                // Monto total calculado
                .montoTotal(calcularMonto(reserva))
                .build();

        // Datos del horario (si se proporcionaron)
        if (horario != null) {
            dto.setIdHorario(horario.getIdHorario());
            dto.setFechaHorario(horario.getFecha());
            dto.setHoraInicio(horario.getHoraInicio());
            dto.setHoraFin(horario.getHoraFin());
        } else {
            // Extraer hora desde fechaInicio de la reserva
            dto.setFechaHorario(reserva.getFechaInicio().toLocalDate());
            dto.setHoraInicio(reserva.getFechaInicio().toLocalTime());
            dto.setHoraFin(reserva.getFechaFin().toLocalTime());
        }

        return dto;
    }

    /**
     * Convierte una entidad Cancha a ReservaDTO (solo campos de cancha).
     * Usado en listarCanchasDisponibles().
     */
    private ReservaDTO mapearCanchaADto(Cancha cancha) {
        return ReservaDTO.builder()
                .idCancha(cancha.getIdCancha())
                .nombreCancha(cancha.getNombre())
                .tipoCancha(cancha.getTipo())
                .precioHora(cancha.getPrecioHora())
                .build();
    }

    /**
     * Convierte una entidad Horario a ReservaDTO (solo campos de horario + cancha).
     * Usado en buscarHorariosLibres().
     */
    private ReservaDTO mapearHorarioADto(Horario horario, Cancha cancha) {
        return ReservaDTO.builder()
                .idHorario(horario.getIdHorario())
                .fechaHorario(horario.getFecha())
                .horaInicio(horario.getHoraInicio())
                .horaFin(horario.getHoraFin())
                .idCancha(cancha.getIdCancha())
                .nombreCancha(cancha.getNombre())
                .precioHora(cancha.getPrecioHora())
                .build();
    }

    /**
     * Calcula el monto total de la reserva.
     * monto = precioHora * horas_reservadas
     * Las horas se calculan como la diferencia entre fechaFin y fechaInicio.
     */
    private BigDecimal calcularMonto(Reserva reserva) {
        long minutos = ChronoUnit.MINUTES.between(
                reserva.getFechaInicio(), reserva.getFechaFin());
        BigDecimal horas = BigDecimal.valueOf(minutos)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return reserva.getCancha().getPrecioHora()
                .multiply(horas)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
