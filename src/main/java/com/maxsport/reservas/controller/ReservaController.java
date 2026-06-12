package com.maxsport.reservas.controller;

import com.maxsport.reservas.dto.ReservaDTO;
import com.maxsport.reservas.model.EstadoReserva;
import com.maxsport.reservas.service.ReservaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * ReservaController
 * ─────────────────────────────────────────────────────────────────────────
 * Controlador Spring MVC para el módulo de Reservas.
 *
 * RUTAS BASE:
 *   /reserva/**       → Solo CLIENTE (definido en SecurityConfig)
 *   /admin/reservas/** → ADMIN y EMPLEADO (definido en SecurityConfig)
 *
 * RUTAS DEL CLIENTE (solo ROLE_CLIENTE):
 *   GET  /reserva/canchas               → catálogo de canchas
 *   GET  /reserva/horarios              → horarios disponibles (AJAX)
 *   GET  /reserva/nueva                 → formulario de nueva reserva
 *   POST /reserva/nueva                 → procesa la creación
 *   POST /reserva/{id}/cancelar         → cancela una reserva propia
 *   GET  /reserva/mis-reservas          → historial del cliente
 *   GET  /reserva/{id}                  → detalle de una reserva
 *
 * RUTAS DE GESTIÓN (ADMIN y EMPLEADO):
 *   GET  /admin/reservas                → listado completo
 *   GET  /admin/reservas/{id}           → detalle admin
 *   POST /admin/reservas/{id}/confirmar → PENDIENTE → CONFIRMADA
 *   POST /admin/reservas/{id}/estado    → cambio de estado libre
 *
 * PATRÓN USADO: POST-REDIRECT-GET (PRG)
 *   Tras cada operación POST exitosa se hace redirect para evitar
 *   que el usuario reenvíe el formulario al refrescar la página.
 * ─────────────────────────────────────────────────────────────────────────
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ReservaController {

    private final ReservaService reservaService;

    // ════════════════════════════════════════════════════════════════════
    // RUTAS DEL CLIENTE
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /reserva/canchas
     * Muestra el catálogo de canchas activas disponibles para reservar.
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/reserva/canchas")
    @PreAuthorize("hasRole('CLIENTE')")
    public String verCanchas(Model model) {
        log.debug("GET /reserva/canchas");

        List<ReservaDTO> canchas = reservaService.listarCanchasDisponibles();
        model.addAttribute("canchas", canchas);

        return "reserva/canchas";
    }

    /**
     * GET /reserva/horarios?idCancha=1&fecha=2024-12-20
     * Retorna los horarios disponibles de una cancha en una fecha.
     *
     * Se usa para actualizar dinámicamente la lista de horarios
     * al seleccionar cancha y fecha en el formulario.
     * Retorna un fragmento HTML (Thymeleaf fragment) en lugar de página completa.
     *
     * Solo accesible para CLIENTE.
     *
     * @DateTimeFormat → le dice a Spring cómo parsear el parámetro de fecha
     */
    @GetMapping("/reserva/horarios")
    @PreAuthorize("hasRole('CLIENTE')")
    public String buscarHorarios(
            @RequestParam Long idCancha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model model) {

        log.debug("GET /reserva/horarios — cancha: {}, fecha: {}", idCancha, fecha);

        List<ReservaDTO> horarios = reservaService.buscarHorariosLibres(idCancha, fecha);
        model.addAttribute("horarios", horarios);
        model.addAttribute("idCancha", idCancha);
        model.addAttribute("fecha",    fecha);

        // Retorna el fragmento horarios::lista para carga dinámica con JS/HTMX
        // Si se carga la página completa, retorna el template completo
        return "reserva/horarios :: lista";
    }

    /**
     * GET /reserva/nueva?idCancha=1
     * Muestra el formulario para crear una nueva reserva.
     * Precarga la cancha seleccionada si viene el parámetro idCancha.
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/reserva/nueva")
    @PreAuthorize("hasRole('CLIENTE')")
    public String mostrarFormularioNueva(
            @RequestParam(required = false) Long idCancha,
            Model model) {

        log.debug("GET /reserva/nueva — idCancha: {}", idCancha);

        // DTO vacío para el formulario Thymeleaf (th:object)
        ReservaDTO dto = new ReservaDTO();
        if (idCancha != null) {
            dto.setIdCanchaRequest(idCancha);
        }

        model.addAttribute("reservaDTO", dto);
        model.addAttribute("canchas", reservaService.listarCanchasDisponibles());
        model.addAttribute("fechaMinima", LocalDate.now().plusDays(1)); // no reservar hoy
        model.addAttribute("horariosUrl", "/reserva/horarios"); // URL para cargar horarios via AJAX

        return "reserva/nueva";
    }

    /**
     * POST /reserva/nueva
     * Procesa la creación de la reserva.
     * Solo accesible para CLIENTE.
     *
     * @Valid → dispara las validaciones del DTO (@NotNull, @Future)
     * BindingResult → captura los errores de validación
     *                 DEBE ir inmediatamente después del @Valid param
     * Authentication → inyectado por Spring Security con el usuario actual
     *
     * Patrón PRG: si todo va bien → redirect a confirmación
     *             si hay error → vuelve al formulario con los errores
     */
    @PostMapping("/reserva/nueva")
    @PreAuthorize("hasRole('CLIENTE')")
    public String procesarNuevaReserva(
            @Valid @ModelAttribute("reservaDTO") ReservaDTO dto,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        log.debug("POST /reserva/nueva — usuario: {}", authentication.getName());

        // ── Errores de validación del formulario ──────────────────────────
        if (bindingResult.hasErrors()) {
            log.warn("Formulario de reserva con errores: {}", bindingResult.getAllErrors());
            model.addAttribute("canchas", reservaService.listarCanchasDisponibles());
            model.addAttribute("fechaMinima", LocalDate.now().plusDays(1));
            return "reserva/nueva";    // vuelve al formulario con los errores
        }

        // ── Crear la reserva en el servicio ───────────────────────────────
        // Los errores de negocio (doble reserva, etc.) los captura GlobalExceptionHandler
        ReservaDTO reservaCreada = reservaService.crearReserva(dto, authentication.getName());

        // ── Patrón PRG: redirect tras éxito ──────────────────────────────
        // Flash attributes sobreviven al redirect y se muestran una sola vez
        redirectAttributes.addFlashAttribute("mensajeExito",
                "¡Reserva creada exitosamente! Tu reserva está PENDIENTE de confirmación.");
        redirectAttributes.addFlashAttribute("reservaCreada", reservaCreada);

        return "redirect:/reserva/" + reservaCreada.getIdReserva();
    }

    /**
     * POST /reserva/{id}/cancelar
     * Cancela una reserva del cliente autenticado.
     * Solo accesible para CLIENTE.
     *
     * Se usa POST (no GET) porque modifica datos.
     * El formulario HTML enviará un campo oculto _method=DELETE
     * o simplemente un botón dentro de un <form method="post">.
     */
    @PostMapping("/reserva/{id}/cancelar")
    @PreAuthorize("hasRole('CLIENTE')")
    public String cancelarReserva(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        log.info("POST /reserva/{}/cancelar — usuario: {}", id, authentication.getName());

        reservaService.cancelarReserva(id, authentication.getName());

        redirectAttributes.addFlashAttribute("mensajeExito",
                "Reserva cancelada correctamente.");

        return "redirect:/reserva/mis-reservas";
    }

    /**
     * GET /reserva/mis-reservas
     * Muestra el historial de reservas del cliente autenticado.
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/reserva/mis-reservas")
    @PreAuthorize("hasRole('CLIENTE')")
    public String misReservas(Authentication authentication, Model model) {
        log.debug("GET /reserva/mis-reservas — usuario: {}", authentication.getName());

        List<ReservaDTO> reservas = reservaService.listarMisReservas(authentication.getName());

        model.addAttribute("reservas",   reservas);
        model.addAttribute("EstadoReserva", EstadoReserva.values()); // para filtros en la vista

        return "reserva/mis-reservas";
    }

    /**
     * GET /reserva/{id}
     * Muestra el detalle de una reserva específica del cliente.
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/reserva/{id}")
    @PreAuthorize("hasRole('CLIENTE')")
    public String detalleReserva(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {

        log.debug("GET /reserva/{} — usuario: {}", id, authentication.getName());

        ReservaDTO reserva = reservaService.obtenerDetalle(id, authentication.getName());

        model.addAttribute("reserva",  reserva);
        model.addAttribute("esAdmin",  false);
        model.addAttribute("estados",  EstadoReserva.values());

        return "reserva/detalle";
    }

    // ════════════════════════════════════════════════════════════════════
    // RUTAS DE GESTIÓN (ADMIN y EMPLEADO)
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/reservas
     * Panel de gestión: listado completo de reservas.
     * Permite filtrar por estado.
     * Accesible para ADMIN y EMPLEADO.
     */
    @GetMapping("/admin/reservas")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String adminListarReservas(
            @RequestParam(required = false) EstadoReserva estado,
            Model model) {

        log.debug("GET /admin/reservas — filtro estado: {}", estado);

        List<ReservaDTO> reservas = (estado != null)
                ? reservaService.listarReservasPorEstado(estado)
                : reservaService.listarTodasLasReservas();

        model.addAttribute("reservas",       reservas);
        model.addAttribute("estados",        EstadoReserva.values());
        model.addAttribute("estadoFiltrado", estado);

        // Contadores por estado para el dashboard
        model.addAttribute("totalPendientes",
                reservaService.listarReservasPorEstado(EstadoReserva.PENDIENTE).size());

        return "admin/reservas/lista";
    }

    /**
     * GET /admin/reservas/{id}
     * Detalle de una reserva en el panel de gestión.
     * Accesible para ADMIN y EMPLEADO.
     */
    @GetMapping("/admin/reservas/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String adminDetalleReserva(@PathVariable Long id, Model model) {
        log.debug("GET /admin/reservas/{}", id);

        model.addAttribute("reserva", reservaService.obtenerDetallePorAdmin(id));
        model.addAttribute("estados", EstadoReserva.values());

        return "admin/reservas/detalle";
    }

    /**
     * POST /admin/reservas/{id}/confirmar
     * Confirma una reserva pendiente.
     * Transición: PENDIENTE → CONFIRMADA
     * Accesible para ADMIN y EMPLEADO.
     */
    @PostMapping("/admin/reservas/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String confirmarReserva(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        log.info("POST /admin/reservas/{}/confirmar", id);

        ReservaDTO actualizada = reservaService.confirmarReserva(id);

        redirectAttributes.addFlashAttribute("mensajeExito",
                String.format("Reserva #%d confirmada exitosamente.", id));

        return "redirect:/admin/reservas/" + id;
    }

    /**
     * POST /admin/reservas/{id}/estado
     * Cambia el estado de una reserva a cualquier estado válido.
     * Accesible para ADMIN y EMPLEADO.
     *
     * El nuevo estado llega como parámetro del formulario HTML:
     * <select name="nuevoEstado">
     */
    @PostMapping("/admin/reservas/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String cambiarEstado(
            @PathVariable Long id,
            @RequestParam EstadoReserva nuevoEstado,
            RedirectAttributes redirectAttributes) {

        log.info("POST /admin/reservas/{}/estado → {}", id, nuevoEstado);

        ReservaDTO actualizada = reservaService.cambiarEstadoReserva(id, nuevoEstado);

        redirectAttributes.addFlashAttribute("mensajeExito",
                String.format("Estado de la reserva #%d cambiado a %s.",
                        id, nuevoEstado));

        return "redirect:/admin/reservas/" + id;
    }
}
