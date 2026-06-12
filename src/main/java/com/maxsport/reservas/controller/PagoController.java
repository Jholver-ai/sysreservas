package com.maxsport.reservas.controller;

import com.maxsport.reservas.dto.PagoDTO;
import com.maxsport.reservas.model.EstadoPago;
import com.maxsport.reservas.model.MetodoPago;
import com.maxsport.reservas.service.PagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * PagoController
 * ─────────────────────────────────────────────────────────────────────────
 * Controlador Spring MVC para el módulo de Pagos.
 *
 * RUTAS DEL CLIENTE (solo ROLE_CLIENTE):
 *   GET  /pago/reserva/{idReserva}/iniciar  → formulario de selección de método
 *   POST /pago/iniciar                      → crea el pago y redirige al QR
 *   GET  /pago/{id}                         → pantalla de pago con QR
 *   GET  /pago/{id}/qr-imagen               → endpoint de imagen PNG (para <img src>)
 *
 * RUTAS DE GESTIÓN (ADMIN y EMPLEADO):
 *   GET  /admin/pagos                       → listado de pagos con filtros
 *   GET  /admin/pagos/{id}                  → detalle del pago + QR
 *   POST /admin/pagos/{id}/confirmar        → PENDIENTE → PAGADO + reserva CONFIRMADA
 *   POST /admin/pagos/{id}/rechazar         → PENDIENTE → RECHAZADO
 *   POST /admin/pagos/{id}/reembolsar       → PAGADO → REEMBOLSADO
 * ─────────────────────────────────────────────────────────────────────────
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class PagoController {

    private final PagoService pagoService;

    // ════════════════════════════════════════════════════════════════════
    // RUTAS DEL CLIENTE
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /pago/reserva/{idReserva}/iniciar
     * Muestra el formulario para elegir el método de pago.
     * Se llega aquí desde la pantalla de detalle de reserva.
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/pago/reserva/{idReserva}/iniciar")
    @PreAuthorize("hasRole('CLIENTE')")
    public String mostrarFormularioPago(
            @PathVariable Long idReserva,
            Model model,
            Authentication authentication) {

        log.debug("GET /pago/reserva/{}/iniciar — usuario: {}", idReserva, authentication.getName());

        // DTO vacío para el formulario con la reserva pre-cargada
        PagoDTO dto = new PagoDTO();
        dto.setIdReservaRequest(idReserva);

        model.addAttribute("pagoDTO",   dto);
        model.addAttribute("metodos",   MetodoPago.values());
        model.addAttribute("idReserva", idReserva);

        return "pago/seleccionar-metodo";
    }

    /**
     * POST /pago/iniciar
     * Procesa la selección de método y crea el pago.
     * Redirige a la pantalla de QR/confirmación.
     * Solo accesible para CLIENTE.
     */
    @PostMapping("/pago/iniciar")
    @PreAuthorize("hasRole('CLIENTE')")
    public String procesarInicioPago(
            @Valid @ModelAttribute("pagoDTO") PagoDTO dto,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        log.debug("POST /pago/iniciar — reserva: {}, método: {}, usuario: {}",
                dto.getIdReservaRequest(), dto.getMetodoPagoRequest(), authentication.getName());

        if (bindingResult.hasErrors()) {
            model.addAttribute("metodos",   MetodoPago.values());
            model.addAttribute("idReserva", dto.getIdReservaRequest());
            return "pago/seleccionar-metodo";
        }

        // Crear el pago y generar el QR (lógica en el service)
        PagoDTO pagoCreado = pagoService.iniciarPago(dto, authentication.getName());

        redirectAttributes.addFlashAttribute("mensajeExito",
                "Pago registrado. Escanea el QR para completar tu pago.");

        // Redirige a la pantalla de QR
        return "redirect:/pago/" + pagoCreado.getIdPago();
    }

    /**
     * GET /pago/{id}
     * Pantalla de pago con el código QR.
     * El QR se genera aquí (o se recibe como flash attribute si viene del POST).
     * Solo accesible para CLIENTE.
     */
    @GetMapping("/pago/{id}")
    @PreAuthorize("hasRole('CLIENTE')")
    public String mostrarPantallaPago(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {

        log.debug("GET /pago/{} — usuario: {}", id, authentication.getName());

        PagoDTO pago = pagoService.obtenerQrPago(id, authentication.getName());

        model.addAttribute("pago",    pago);
        model.addAttribute("esAdmin", false);

        return "pago/pantalla-pago";
    }

    /**
     * GET /pago/{id}/qr-imagen
     * Endpoint que devuelve la imagen QR directamente como PNG.
     * Solo accesible para CLIENTE.
     *
     * El HTML puede usarlo así (sin Base64 incrustado):
     *   <img th:src="@{/pago/{id}/qr-imagen(id=${pago.idPago})}" alt="QR">
     *
     * ResponseEntity<byte[]> permite controlar el Content-Type y los headers.
     * MediaType.IMAGE_PNG_VALUE → el navegador muestra la imagen correctamente.
     */
    @GetMapping("/pago/{id}/qr-imagen")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<byte[]> descargarQrImagen(
            @PathVariable Long id,
            Authentication authentication) {

        log.debug("GET /pago/{}/qr-imagen", id);

        byte[] imagenPng = pagoService.obtenerQrComoBytes(id, authentication.getName());

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                // Cache-Control: permite que el navegador cachee la imagen 5 minutos
                .header(HttpHeaders.CACHE_CONTROL, "max-age=300")
                // Content-Disposition: inline → el navegador muestra la imagen, no la descarga
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"qr-pago-" + id + ".png\"")
                .body(imagenPng);
    }

    // ════════════════════════════════════════════════════════════════════
    // RUTAS DE GESTIÓN (ADMIN y EMPLEADO)
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/pagos
     * Listado de todos los pagos con filtro por estado.
     * Accesible para ADMIN y EMPLEADO.
     */
    @GetMapping("/admin/pagos")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String adminListarPagos(
            @RequestParam(required = false) EstadoPago estado,
            Model model) {

        log.debug("GET /admin/pagos — filtro: {}", estado);

        List<PagoDTO> pagos = (estado != null)
                ? pagoService.listarPagosPorEstado(estado)
                : pagoService.listarTodosPagos();

        model.addAttribute("pagos",         pagos);
        model.addAttribute("estados",       EstadoPago.values());
        model.addAttribute("estadoFiltrado", estado);
        model.addAttribute("metodos",       MetodoPago.values());

        // Contadores para el resumen de estados
        model.addAttribute("pagosPendientes",
                pagoService.listarPagosPorEstado(EstadoPago.PENDIENTE).size());
        model.addAttribute("pagosPagados",
                pagoService.listarPagosPorEstado(EstadoPago.PAGADO).size());
        model.addAttribute("pagosRechazados",
                pagoService.listarPagosPorEstado(EstadoPago.RECHAZADO).size());
        model.addAttribute("totalRecaudado",
                pagoService.listarPagosPorEstado(EstadoPago.PAGADO).stream()
                        .map(p -> p.getMonto() != null ? p.getMonto() : java.math.BigDecimal.ZERO)
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));

        return "admin/pagos/lista";
    }

    /**
     * GET /admin/pagos/{id}
     * Detalle de un pago en el panel de gestión, incluye el QR.
     * Accesible para ADMIN y EMPLEADO.
     */
    @GetMapping("/admin/pagos/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String adminDetallePago(@PathVariable Long id, Model model) {
        log.debug("GET /admin/pagos/{}", id);

        model.addAttribute("pago",    pagoService.obtenerDetallePorAdmin(id));
        model.addAttribute("estados", EstadoPago.values());

        return "admin/pagos/detalle";
    }

    /**
     * POST /admin/pagos/{id}/confirmar
     * Confirma el pago → PAGADO y la reserva → CONFIRMADA.
     * Accesible para ADMIN y EMPLEADO.
     */
    @PostMapping("/admin/pagos/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String confirmarPago(
            @PathVariable Long id,
            @RequestParam(required = false) String numeroOperacion,
            @RequestParam(required = false) String observaciones,
            RedirectAttributes redirectAttributes) {

        log.info("POST /admin/pagos/{}/confirmar — operación: {}", id, numeroOperacion);

        pagoService.confirmarPago(id, numeroOperacion, observaciones);

        redirectAttributes.addFlashAttribute("mensajeExito",
                String.format("✅ Pago #%d confirmado. La reserva fue actualizada a CONFIRMADA.", id));

        return "redirect:/admin/pagos/" + id;
    }

    /**
     * POST /admin/pagos/{id}/rechazar
     * Rechaza un pago pendiente.
     * Accesible para ADMIN y EMPLEADO.
     */
    @PostMapping("/admin/pagos/{id}/rechazar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String rechazarPago(
            @PathVariable Long id,
            @RequestParam(required = false) String observaciones,
            RedirectAttributes redirectAttributes) {

        log.info("POST /admin/pagos/{}/rechazar", id);

        pagoService.rechazarPago(id, observaciones);

        redirectAttributes.addFlashAttribute("mensajeExito",
                String.format("❌ Pago #%d rechazado.", id));

        return "redirect:/admin/pagos/" + id;
    }

    /**
     * POST /admin/pagos/{id}/reembolsar
     * Marca un pago como reembolsado.
     * Accesible para ADMIN y EMPLEADO.
     */
    @PostMapping("/admin/pagos/{id}/reembolsar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public String reembolsarPago(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        log.info("POST /admin/pagos/{}/reembolsar", id);

        pagoService.reembolsarPago(id);

        redirectAttributes.addFlashAttribute("mensajeExito",
                String.format("💰 Pago #%d marcado como reembolsado.", id));

        return "redirect:/admin/pagos/" + id;
    }
}
