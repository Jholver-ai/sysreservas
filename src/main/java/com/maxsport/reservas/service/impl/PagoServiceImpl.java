package com.maxsport.reservas.service.impl;

import com.maxsport.reservas.dto.PagoDTO;
import com.maxsport.reservas.exception.RecursoNoEncontradoException;
import com.maxsport.reservas.exception.ReservaException;
import com.maxsport.reservas.model.*;
import com.maxsport.reservas.repository.PagoRepository;
import com.maxsport.reservas.repository.ReservaRepository;
import com.maxsport.reservas.repository.UsuarioRepository;
import com.maxsport.reservas.service.PagoService;
import com.maxsport.reservas.utils.QrGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PagoServiceImpl
 * ─────────────────────────────────────────────────────────────────────────
 * Implementación del servicio de pagos.
 *
 * RESPONSABILIDADES:
 *  - Crear y gestionar el ciclo de vida de los pagos
 *  - Coordinar con QrGeneratorService para generar los QR
 *  - Mantener sincronizados los estados de Pago y Reserva
 *  - Inyectar los números de Yape/Plin desde application.properties
 *
 * INYECCIÓN DE CONFIGURACIÓN:
 *  @Value("${pago.yape.numero}") → Lee el número Yape desde
 *  application.properties. Si la property no existe, usa el valor default.
 *  Esto permite cambiarlo sin recompilar.
 * ─────────────────────────────────────────────────────────────────────────
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PagoServiceImpl implements PagoService {

    private final PagoRepository    pagoRepository;
    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final QrGeneratorService qrGeneratorService;

    /**
     * Número de teléfono Yape del negocio.
     * Se lee desde application.properties → pago.yape.numero
     * Si no está configurado, usa el valor por defecto.
     */
    @Value("${pago.yape.numero:999000001}")
    private String numeroYape;

    /**
     * Número de teléfono Plin del negocio.
     */
    @Value("${pago.plin.numero:999000002}")
    private String numeroPlin;

    /**
     * Nombre del titular de la cuenta Yape (para mostrar en pantalla).
     */
    @Value("${pago.yape.titular:MaxSport Canchas}")
    private String titularYape;

    /**
     * Nombre del titular de la cuenta Plin.
     */
    @Value("${pago.plin.titular:MaxSport Canchas}")
    private String titularPlin;

    // ════════════════════════════════════════════════════════════════════
    // OPERACIONES DEL CLIENTE
    // ════════════════════════════════════════════════════════════════════

    /**
     * Crea el pago y genera el QR en una sola transacción.
     *
     * FLUJO:
     *  1. Cargar y validar la reserva
     *  2. Verificar que el usuario sea dueño de la reserva
     *  3. Verificar que no exista ya un pago activo
     *  4. Calcular monto desde la reserva
     *  5. Crear Pago(PENDIENTE) en BD
     *  6. Generar QR si método = YAPE o PLIN
     *  7. Retornar DTO con qrBase64
     */
    @Override
    @Transactional
    public PagoDTO iniciarPago(PagoDTO dto, String correoUsuario) {
        log.info("Iniciando pago — reserva: {}, método: {}, usuario: {}",
                dto.getIdReservaRequest(), dto.getMetodoPagoRequest(), correoUsuario);

        // ── 1. Cargar y validar reserva ───────────────────────────────────
        Reserva reserva = obtenerReservaValidada(dto.getIdReservaRequest(), correoUsuario);

        // ── 2. Verificar que no exista pago activo para esta reserva ──────
        pagoRepository.findByReserva(reserva).ifPresent(pagoExistente -> {
            if (pagoExistente.getEstadoPago() != EstadoPago.RECHAZADO) {
                throw new ReservaException("PAGO_EXISTENTE",
                        "Esta reserva ya tiene un pago en proceso (estado: "
                        + pagoExistente.getEstadoPago() + ")");
            }
        });

        // ── 3. Calcular monto ─────────────────────────────────────────────
        BigDecimal monto = calcularMontoReserva(reserva);

        // ── 4. Crear y persistir el pago ──────────────────────────────────
        Pago pago = new Pago(monto, dto.getMetodoPagoRequest(), reserva);
        pago.setObservaciones(dto.getObservacionesRequest());
        Pago pagoGuardado = pagoRepository.save(pago);

        log.info("Pago creado — ID: {}, monto: S/{}, método: {}",
                pagoGuardado.getIdPago(), monto, dto.getMetodoPagoRequest());

        // ── 5. Generar QR si aplica ───────────────────────────────────────
        String codigoReserva  = "RES-" + reserva.getIdReserva();
        String qrBase64       = generarQrSegunMetodo(
                dto.getMetodoPagoRequest(), monto, codigoReserva);

        return mapearPagoADto(pagoGuardado, qrBase64);
    }

    /**
     * Retorna los datos del pago con el QR regenerado.
     */
    @Override
    @Transactional(readOnly = true)
    public PagoDTO obtenerQrPago(Long idPago, String correoUsuario) {
        Pago pago = obtenerPagoValidado(idPago, correoUsuario);

        String codigoReserva = "RES-" + pago.getReserva().getIdReserva();
        String qrBase64 = generarQrSegunMetodo(
                pago.getMetodoPago(), pago.getMonto(), codigoReserva);

        return mapearPagoADto(pago, qrBase64);
    }

    /**
     * Devuelve el QR como bytes PNG para el endpoint de imagen.
     */
    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerQrComoBytes(Long idPago, String correoUsuario) {
        Pago pago = obtenerPagoValidado(idPago, correoUsuario);

        if (!pago.getMetodoPago().isGeneraQr()) {
            throw new ReservaException("SIN_QR",
                    "Este método de pago no genera código QR");
        }

        String codigoReserva = "RES-" + pago.getReserva().getIdReserva();
        String contenido = construirContenidoQr(
                pago.getMetodoPago(), pago.getMonto(), codigoReserva);

        return qrGeneratorService.generarQrBytes(contenido);
    }

    /**
     * Retorna el detalle sin regenerar QR.
     */
    @Override
    @Transactional(readOnly = true)
    public PagoDTO obtenerDetallePago(Long idPago, String correoUsuario) {
        return mapearPagoADto(obtenerPagoValidado(idPago, correoUsuario), null);
    }

    /**
     * Busca el pago asociado a una reserva del cliente.
     */
    @Override
    @Transactional(readOnly = true)
    public PagoDTO obtenerPagoPorReserva(Long idReserva, String correoUsuario) {
        Reserva reserva = obtenerReservaValidada(idReserva, correoUsuario);

        Pago pago = pagoRepository.findByReserva(reserva)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe pago para la reserva " + idReserva));

        String codigoReserva = "RES-" + reserva.getIdReserva();
        String qrBase64 = generarQrSegunMetodo(
                pago.getMetodoPago(), pago.getMonto(), codigoReserva);

        return mapearPagoADto(pago, qrBase64);
    }

    // ════════════════════════════════════════════════════════════════════
    // OPERACIONES DEL ADMINISTRADOR
    // ════════════════════════════════════════════════════════════════════

    /**
     * Confirma el pago y actualiza el estado de la reserva a CONFIRMADA.
     *
     * TRANSICIÓN ATÓMICA:
     *   Pago:    PENDIENTE → PAGADO
     *   Reserva: PENDIENTE → CONFIRMADA
     *
     * @Transactional garantiza que ambas actualizaciones sean atómicas.
     */
    @Override
    @Transactional
    public PagoDTO confirmarPago(Long idPago, String numeroOperacion, String observaciones) {
        log.info("Admin: confirmando pago {}", idPago);

        Pago pago = obtenerPagoPorId(idPago);

        if (pago.getEstadoPago() != EstadoPago.PENDIENTE) {
            throw new ReservaException("ESTADO_PAGO_INVALIDO",
                    "Solo se pueden confirmar pagos en estado PENDIENTE. " +
                    "Estado actual: " + pago.getEstadoPago());
        }

        // Actualizar pago
        pago.setEstadoPago(EstadoPago.PAGADO);
        pago.setNumeroOperacion(numeroOperacion);
        pago.setObservaciones(observaciones);
        pago.setFechaPago(LocalDateTime.now());
        pagoRepository.save(pago);

        // Sincronizar estado de la reserva → CONFIRMADA
        Reserva reserva = pago.getReserva();
        if (reserva.getEstado() == EstadoReserva.PENDIENTE) {
            reserva.setEstado(EstadoReserva.CONFIRMADA);
            reservaRepository.save(reserva);
            log.info("Reserva {} actualizada a CONFIRMADA tras confirmación de pago", reserva.getIdReserva());
        }

        log.info("Pago {} confirmado — operación: {}", idPago, numeroOperacion);
        return mapearPagoADto(pago, null);
    }

    /**
     * Rechaza el pago: PENDIENTE → RECHAZADO.
     */
    @Override
    @Transactional
    public PagoDTO rechazarPago(Long idPago, String observaciones) {
        log.info("Admin: rechazando pago {}", idPago);

        Pago pago = obtenerPagoPorId(idPago);

        if (pago.getEstadoPago() != EstadoPago.PENDIENTE) {
            throw new ReservaException("ESTADO_PAGO_INVALIDO",
                    "Solo se pueden rechazar pagos PENDIENTES. " +
                    "Estado actual: " + pago.getEstadoPago());
        }

        pago.setEstadoPago(EstadoPago.RECHAZADO);
        pago.setObservaciones(observaciones);
        pagoRepository.save(pago);

        log.info("Pago {} rechazado", idPago);
        return mapearPagoADto(pago, null);
    }

    /**
     * Reembolsa un pago: PAGADO → REEMBOLSADO.
     */
    @Override
    @Transactional
    public PagoDTO reembolsarPago(Long idPago) {
        log.info("Admin: reembolsando pago {}", idPago);

        Pago pago = obtenerPagoPorId(idPago);

        if (pago.getEstadoPago() != EstadoPago.PAGADO) {
            throw new ReservaException("ESTADO_PAGO_INVALIDO",
                    "Solo se pueden reembolsar pagos en estado PAGADO. " +
                    "Estado actual: " + pago.getEstadoPago());
        }

        pago.setEstadoPago(EstadoPago.REEMBOLSADO);
        pagoRepository.save(pago);

        log.info("Pago {} reembolsado", idPago);
        return mapearPagoADto(pago, null);
    }

    /**
     * Lista todos los pagos, más recientes primero.
     */
    @Override
    @Transactional(readOnly = true)
    public List<PagoDTO> listarTodosPagos() {
        return pagoRepository.findAll()
                .stream()
                .sorted((a, b) -> {
                    if (b.getFechaPago() == null) return -1;
                    if (a.getFechaPago() == null) return 1;
                    return b.getFechaPago().compareTo(a.getFechaPago());
                })
                .map(p -> mapearPagoADto(p, null))
                .collect(Collectors.toList());
    }

    /**
     * Lista pagos filtrados por estado.
     */
    @Override
    @Transactional(readOnly = true)
    public List<PagoDTO> listarPagosPorEstado(EstadoPago estado) {
        return pagoRepository.findByEstadoPago(estado.name())
                .stream()
                .map(p -> mapearPagoADto(p, null))
                .collect(Collectors.toList());
    }

    /**
     * Detalle de un pago sin restricción de usuario (solo admin).
     */
    @Override
    @Transactional(readOnly = true)
    public PagoDTO obtenerDetallePorAdmin(Long idPago) {
        Pago pago = obtenerPagoPorId(idPago);
        String codigoReserva = "RES-" + pago.getReserva().getIdReserva();
        String qrBase64 = generarQrSegunMetodo(
                pago.getMetodoPago(), pago.getMonto(), codigoReserva);
        return mapearPagoADto(pago, qrBase64);
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — VALIDACIONES
    // ════════════════════════════════════════════════════════════════════

    /** Carga la reserva y verifica que pertenezca al usuario autenticado. */
    private Reserva obtenerReservaValidada(Long idReserva, String correoUsuario) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva", idReserva));

        if (!reserva.getUsuario().getCorreo().equals(correoUsuario)) {
            throw new ReservaException("RESERVA_AJENA",
                    "No tienes permiso para pagar esta reserva");
        }
        return reserva;
    }

    /** Carga el pago y verifica que pertenezca al usuario autenticado. */
    private Pago obtenerPagoValidado(Long idPago, String correoUsuario) {
        Pago pago = obtenerPagoPorId(idPago);

        if (!pago.getReserva().getUsuario().getCorreo().equals(correoUsuario)) {
            throw new ReservaException("PAGO_AJENO",
                    "No tienes permiso para ver este pago");
        }
        return pago;
    }

    /** Carga el pago por ID o lanza excepción. */
    private Pago obtenerPagoPorId(Long idPago) {
        return pagoRepository.findById(idPago)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pago", idPago));
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — QR
    // ════════════════════════════════════════════════════════════════════

    /**
     * Genera el QR según el método de pago.
     * Retorna null si el método no genera QR (EFECTIVO).
     */
    private String generarQrSegunMetodo(MetodoPago metodo,
                                         BigDecimal monto,
                                         String codigoReserva) {
        if (metodo == null || !metodo.isGeneraQr()) {
            return null;
        }

        return switch (metodo) {
            case YAPE -> qrGeneratorService.generarQrYape(numeroYape, monto, codigoReserva);
            case PLIN -> qrGeneratorService.generarQrPlin(numeroPlin, monto, codigoReserva);
            default   -> null;
        };
    }

    /**
     * Construye el texto que se codifica en el QR (para generarQrBytes).
     */
    private String construirContenidoQr(MetodoPago metodo,
                                         BigDecimal monto,
                                         String codigoReserva) {
        return switch (metodo) {
            case YAPE -> String.format("YAPE|%s|%.2f|%s", numeroYape, monto, codigoReserva);
            case PLIN -> String.format("PLIN|%s|%.2f|%s", numeroPlin, monto, codigoReserva);
            default   -> codigoReserva;
        };
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — CÁLCULO Y MAPEO
    // ════════════════════════════════════════════════════════════════════

    /** Calcula el monto de la reserva: precioHora × horas. */
    private BigDecimal calcularMontoReserva(Reserva reserva) {
        long minutos = ChronoUnit.MINUTES.between(
                reserva.getFechaInicio(), reserva.getFechaFin());
        BigDecimal horas = BigDecimal.valueOf(minutos)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return reserva.getCancha().getPrecioHora()
                .multiply(horas)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Convierte Pago → PagoDTO.
     * Desnormaliza datos de Reserva, Cancha y Usuario para la vista.
     *
     * @param pago      entidad a convertir
     * @param qrBase64  QR ya generado (null si no aplica o no se requiere)
     */
    private PagoDTO mapearPagoADto(Pago pago, String qrBase64) {
        Reserva reserva = pago.getReserva();
        String  codigo  = "RES-" + reserva.getIdReserva();

        // Determinar número destino según el método de pago
        String numeroDestino = switch (pago.getMetodoPago()) {
            case YAPE -> titularYape + " — " + numeroYape;
            case PLIN -> titularPlin + " — " + numeroPlin;
            default   -> "Pago en efectivo en el local";
        };

        return PagoDTO.builder()
                .idPago(pago.getIdPago())
                .monto(pago.getMonto())
                .metodoPago(pago.getMetodoPago())
                .estadoPago(pago.getEstadoPago())
                .fechaPago(pago.getFechaPago())
                .numeroOperacion(pago.getNumeroOperacion())
                .observaciones(pago.getObservaciones())
                // Datos de la reserva
                .idReserva(reserva.getIdReserva())
                .codigoReserva(codigo)
                .nombreCancha(reserva.getCancha().getNombre())
                .nombreUsuario(reserva.getUsuario().getNombre())
                .correoUsuario(reserva.getUsuario().getCorreo())
                // QR y número destino
                .qrBase64(qrBase64)
                .numeroDestino(numeroDestino)
                .build();
    }
}
