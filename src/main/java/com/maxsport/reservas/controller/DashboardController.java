package com.maxsport.reservas.controller;

import com.maxsport.reservas.dto.ReservaDTO;
import com.maxsport.reservas.model.EstadoReserva;
import com.maxsport.reservas.repository.CanchaRepository;
import com.maxsport.reservas.repository.PagoRepository;
import com.maxsport.reservas.repository.ReservaRepository;
import com.maxsport.reservas.service.ReservaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DashboardController
 * Maneja la pantalla principal del administrador: /admin/dashboard
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final ReservaRepository reservaRepository;
    private final PagoRepository    pagoRepository;
    private final CanchaRepository  canchaRepository;
    private final ReservaService    reservaService;

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public String dashboard(Model model) {
        log.debug("GET /admin/dashboard");

        // Estadísticas
        long totalReservas      = reservaRepository.count();
        long reservasPendientes = reservaRepository.countByEstado(EstadoReserva.PENDIENTE);
        long totalCanchas       = canchaRepository.countByActivoTrue();

        // Total ingresos (solo pagos PAGADOS)
        BigDecimal ingresoTotal = pagoRepository.findAll().stream()
                .filter(p -> p.getEstadoPago() != null &&
                             p.getEstadoPago().name().equals("PAGADO"))
                .map(p -> p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Últimas 10 reservas (cualquier estado)
        List<ReservaDTO> reservasRecientes = reservaRepository
                .findAllOrderByFechaInicioDesc()
                .stream()
                .limit(10)
                .map(r -> reservaService.obtenerDetallePorAdmin(r.getIdReserva()))
                .collect(Collectors.toList());

        model.addAttribute("totalReservas",      totalReservas);
        model.addAttribute("reservasPendientes", reservasPendientes);
        model.addAttribute("totalCanchas",       totalCanchas);
        model.addAttribute("ingresoTotal",       ingresoTotal);
        model.addAttribute("reservasRecientes",  reservasRecientes);

        return "admin/dashboard";
    }
}
