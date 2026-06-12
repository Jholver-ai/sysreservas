package com.maxsport.reservas.controller;

import com.maxsport.reservas.service.ReporteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * ReporteController
 * ─────────────────────────────────────────────────────────────────────────
 * Controlador Spring MVC para el módulo de Reportes Excel.
 * Todas las rutas están bajo /admin/reportes → solo ROLE_ADMIN.
 *
 * RUTAS:
 *   GET /admin/reportes                   → panel de descarga (vista HTML)
 *   GET /admin/reportes/reservas          → descarga Excel de reservas
 *   GET /admin/reportes/ingresos          → descarga Excel de ingresos
 *   GET /admin/reportes/ocupacion         → descarga Excel de ocupación
 *
 * PATRÓN DE DESCARGA:
 *   El método retorna ResponseEntity<byte[]> con dos headers clave:
 *
 *   Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet
 *     → Le dice al navegador que es un archivo Excel .xlsx
 *
 *   Content-Disposition: attachment; filename="reporte_xxx_20241220.xlsx"
 *     → Fuerza la descarga en lugar de mostrar el archivo en el navegador
 *     → El nombre incluye la fecha para identificar el archivo fácilmente
 * ─────────────────────────────────────────────────────────────────────────
 */
@Controller
@RequestMapping("/admin/reportes")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class ReporteController {

    private final ReporteService reporteService;

    /** MediaType del archivo .xlsx (estándar OOXML de Microsoft) */
    private static final MediaType MEDIA_XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    // ════════════════════════════════════════════════════════════════════
    // PANEL DE REPORTES (vista HTML)
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/reportes
     * Muestra el panel de descargas con los tres botones de reporte.
     * Permite seleccionar rango de fechas antes de descargar.
     */
    @GetMapping
    public String panelReportes(Model model) {
        model.addAttribute("fechaHoy",      LocalDate.now());
        model.addAttribute("fechaInicioMes", LocalDate.now().withDayOfMonth(1));
        return "admin/reportes/panel";
    }

    // ════════════════════════════════════════════════════════════════════
    // DESCARGA — REPORTE RESERVAS
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/reportes/reservas?desde=2024-01-01&hasta=2024-12-31
     *
     * Genera y descarga el archivo Excel con todas las reservas.
     * Los parámetros de fecha son opcionales: sin ellos descarga todo.
     *
     * @param desde fecha de inicio del filtro (ISO: yyyy-MM-dd)
     * @param hasta fecha de fin del filtro (ISO: yyyy-MM-dd)
     */
    @GetMapping("/reservas")
    public ResponseEntity<byte[]> descargarReporteReservas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta)
            throws IOException {

        log.info("Descargando reporte de reservas — desde: {}, hasta: {}", desde, hasta);

        byte[] contenido = reporteService.generarReporteReservas(desde, hasta);
        String nombreArchivo = "reporte_reservas_" + LocalDate.now().format(FMT) + ".xlsx";

        return ResponseEntity.ok()
                .contentType(MEDIA_XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(contenido);
    }

    // ════════════════════════════════════════════════════════════════════
    // DESCARGA — REPORTE INGRESOS
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/reportes/ingresos?desde=2024-01-01&hasta=2024-12-31
     *
     * Genera y descarga el Excel de ingresos (pagos) con hoja de resumen
     * por método de pago (Yape / Plin / Efectivo).
     */
    @GetMapping("/ingresos")
    public ResponseEntity<byte[]> descargarReporteIngresos(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta)
            throws IOException {

        log.info("Descargando reporte de ingresos — desde: {}, hasta: {}", desde, hasta);

        byte[] contenido = reporteService.generarReporteIngresos(desde, hasta);
        String nombreArchivo = "reporte_ingresos_" + LocalDate.now().format(FMT) + ".xlsx";

        return ResponseEntity.ok()
                .contentType(MEDIA_XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(contenido);
    }

    // ════════════════════════════════════════════════════════════════════
    // DESCARGA — REPORTE OCUPACIÓN
    // ════════════════════════════════════════════════════════════════════

    /**
     * GET /admin/reportes/ocupacion
     *
     * Genera y descarga el Excel de ocupación de canchas.
     * No acepta filtro de fechas: muestra el histórico completo
     * de reservas confirmadas/completadas por cancha.
     */
    @GetMapping("/ocupacion")
    public ResponseEntity<byte[]> descargarReporteOcupacion() throws IOException {

        log.info("Descargando reporte de ocupación de canchas");

        byte[] contenido = reporteService.generarReporteOcupacion();
        String nombreArchivo = "reporte_ocupacion_" + LocalDate.now().format(FMT) + ".xlsx";

        return ResponseEntity.ok()
                .contentType(MEDIA_XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(contenido);
    }
}
