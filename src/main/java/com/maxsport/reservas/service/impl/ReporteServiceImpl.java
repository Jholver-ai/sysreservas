package com.maxsport.reservas.service.impl;

import com.maxsport.reservas.model.Pago;
import com.maxsport.reservas.model.Reserva;
import com.maxsport.reservas.repository.CanchaRepository;
import com.maxsport.reservas.repository.PagoRepository;
import com.maxsport.reservas.repository.ReservaRepository;
import com.maxsport.reservas.service.ReporteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * ReporteServiceImpl
 * ─────────────────────────────────────────────────────────────────────────
 * Implementación del servicio de reportes usando Apache POI (XSSF = .xlsx).
 *
 * CLASES POI USADAS:
 *   XSSFWorkbook   → libro Excel (.xlsx, formato Open XML)
 *   XSSFSheet      → hoja dentro del libro
 *   XSSFRow        → fila de la hoja
 *   XSSFCell       → celda individual
 *   XSSFCellStyle  → estilos: color de fondo, fuente, bordes, alineación
 *   XSSFFont       → configuración de fuente (negrita, tamaño, color)
 *   XSSFColor      → color RGB personalizado
 *   DataFormat     → formato de celda (fecha, número, moneda)
 *
 * PATRÓN DE GENERACIÓN:
 *   1. Crear XSSFWorkbook
 *   2. Crear estilos reutilizables (cabeceras, datos, totales, títulos)
 *   3. Crear hoja y escribir título + metadatos
 *   4. Escribir fila de cabeceras
 *   5. Iterar datos y escribir filas
 *   6. Agregar filas de totales (si aplica)
 *   7. Ajustar ancho de columnas con autoSizeColumn()
 *   8. Volcar a ByteArrayOutputStream → byte[]
 * ─────────────────────────────────────────────────────────────────────────
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReporteServiceImpl implements ReporteService {

    private final ReservaRepository reservaRepository;
    private final PagoRepository    pagoRepository;
    private final CanchaRepository  canchaRepository;

    // Máximo de horas disponibles por cancha al mes (30 días × 14 horas/día)
    private static final double HORAS_MAX_MES = 30 * 14.0;

    private static final DateTimeFormatter FMT_FECHA     = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_NOMBRE    = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    // ════════════════════════════════════════════════════════════════════
    // REPORTE 1 — RESERVAS
    // ════════════════════════════════════════════════════════════════════

    /**
     * Genera el Excel de reservas con columnas:
     * ID | Cliente | Cancha | Tipo | Fecha | Hora Inicio | Hora Fin | Estado | Horas | Monto
     */
    @Override
    @Transactional(readOnly = true)
    public byte[] generarReporteReservas(LocalDate desde, LocalDate hasta) throws IOException {
        log.info("Generando reporte de reservas — desde: {}, hasta: {}", desde, hasta);

        // Obtener datos
        List<Reserva> reservas = obtenerReservasFiltradas(desde, hasta);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {

            // Crear estilos
            EstilosExcel estilos = new EstilosExcel(workbook);

            // Crear hoja
            XSSFSheet sheet = workbook.createSheet("Reservas");
            sheet.setDefaultColumnWidth(18);

            // Fila 0: Título principal (celdas combinadas A1:J1)
            escribirTitulo(sheet, estilos,
                    "REPORTE DE RESERVAS — MaxSport",
                    construirSubtitulo(desde, hasta), 10);

            // Fila 2: Cabeceras de columna
            String[] cabeceras = {
                "ID", "Cliente", "Correo", "Cancha", "Tipo",
                "Fecha", "Hora Inicio", "Hora Fin", "Estado", "Monto (S/)"
            };
            int filaActual = escribirCabeceras(sheet, estilos, cabeceras, 2);

            // Filas de datos
            BigDecimal totalMonto = BigDecimal.ZERO;
            for (Reserva r : reservas) {
                XSSFRow row = sheet.createRow(filaActual++);
                int col = 0;

                BigDecimal monto = calcularMonto(r);
                totalMonto = totalMonto.add(monto);

                crearCeldaNumero(row, col++, r.getIdReserva(),      estilos.datos);
                crearCeldaTexto (row, col++, r.getUsuario().getNombre(),   estilos.datos);
                crearCeldaTexto (row, col++, r.getUsuario().getCorreo(),   estilos.datos);
                crearCeldaTexto (row, col++, r.getCancha().getNombre(),    estilos.datos);
                crearCeldaTexto (row, col++, r.getCancha().getTipo(),      estilos.datos);
                crearCeldaTexto (row, col++, r.getFechaInicio().format(FMT_FECHA),   estilos.datos);
                crearCeldaTexto (row, col++, r.getFechaInicio().format(DateTimeFormatter.ofPattern("HH:mm")), estilos.datos);
                crearCeldaTexto (row, col++, r.getFechaFin().format(DateTimeFormatter.ofPattern("HH:mm")),   estilos.datos);

                // Estado con color de fondo según valor
                crearCeldaEstado(row, col++, r.getEstado().name(), estilos, workbook);
                crearCeldaMoneda(row, col,   monto,                estilos.datos);
            }

            // Fila de totales
            XSSFRow rowTotal = sheet.createRow(filaActual + 1);
            crearCeldaTexto(rowTotal, 0, "TOTAL REGISTROS: " + reservas.size(), estilos.total);
            for (int i = 1; i <= 8; i++) crearCeldaTexto(rowTotal, i, "", estilos.total);
            crearCeldaMoneda(rowTotal, 9, totalMonto, estilos.total);

            // Ajustar anchos automáticamente
            for (int i = 0; i < cabeceras.length; i++) sheet.autoSizeColumn(i);

            // Anchos mínimos para columnas pequeñas
            sheet.setColumnWidth(0, 2000);  // ID
            sheet.setColumnWidth(5, 3500);  // Fecha
            sheet.setColumnWidth(6, 3000);  // Hora Inicio
            sheet.setColumnWidth(7, 3000);  // Hora Fin

            // Inmovilizar la fila de cabeceras al hacer scroll
            sheet.createFreezePane(0, 3);

            log.info("Reporte reservas generado — {} filas", reservas.size());
            return workbookToBytes(workbook);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // REPORTE 2 — INGRESOS
    // ════════════════════════════════════════════════════════════════════

    /**
     * Genera el Excel de ingresos con columnas:
     * ID Pago | Reserva | Cliente | Cancha | Monto | Método Pago | Estado | Fecha Pago
     * + hoja resumen con totales por método de pago
     */
    @Override
    @Transactional(readOnly = true)
    public byte[] generarReporteIngresos(LocalDate desde, LocalDate hasta) throws IOException {
        log.info("Generando reporte de ingresos — desde: {}, hasta: {}", desde, hasta);

        List<Pago> pagos = obtenerPagosFiltrados(desde, hasta);

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {

            EstilosExcel estilos = new EstilosExcel(workbook);

            // ── Hoja 1: Detalle de pagos ──────────────────────────────
            XSSFSheet sheet = workbook.createSheet("Detalle Ingresos");
            sheet.setDefaultColumnWidth(18);

            escribirTitulo(sheet, estilos,
                    "REPORTE DE INGRESOS — MaxSport",
                    construirSubtitulo(desde, hasta), 8);

            String[] cabeceras = {
                "ID Pago", "Reserva", "Cliente", "Cancha",
                "Monto (S/)", "Método Pago", "Estado Pago", "Fecha Pago"
            };
            int filaActual = escribirCabeceras(sheet, estilos, cabeceras, 2);

            BigDecimal totalGeneral = BigDecimal.ZERO;
            BigDecimal totalYape    = BigDecimal.ZERO;
            BigDecimal totalPlin    = BigDecimal.ZERO;
            BigDecimal totalEfectivo = BigDecimal.ZERO;

            for (Pago p : pagos) {
                XSSFRow row = sheet.createRow(filaActual++);
                int col = 0;

                crearCeldaNumero(row, col++, p.getIdPago(),                                            estilos.datos);
                crearCeldaTexto (row, col++, "RES-" + p.getReserva().getIdReserva(),                   estilos.datos);
                crearCeldaTexto (row, col++, p.getReserva().getUsuario().getNombre(),                   estilos.datos);
                crearCeldaTexto (row, col++, p.getReserva().getCancha().getNombre(),                    estilos.datos);
                crearCeldaMoneda(row, col++, p.getMonto(),                                              estilos.datos);
                crearCeldaTexto (row, col++, p.getMetodoPago().getEtiqueta(),                          estilos.datos);
                crearCeldaEstadoPago(row, col++, p.getEstadoPago().name(), estilos, workbook);
                crearCeldaTexto (row, col,   p.getFechaPago() != null
                        ? p.getFechaPago().format(FMT_FECHA_HORA) : "—",                               estilos.datos);

                // Acumuladores por método
                totalGeneral = totalGeneral.add(p.getMonto());
                switch (p.getMetodoPago()) {
                    case YAPE    -> totalYape     = totalYape.add(p.getMonto());
                    case PLIN    -> totalPlin     = totalPlin.add(p.getMonto());
                    case EFECTIVO -> totalEfectivo = totalEfectivo.add(p.getMonto());
                }
            }

            // Fila separadora
            filaActual++;

            // Totales por método
            escribirFilaTotal(sheet, estilos, filaActual++,
                    "Total Yape",     totalYape,     2, 4);
            escribirFilaTotal(sheet, estilos, filaActual++,
                    "Total Plin",     totalPlin,     2, 4);
            escribirFilaTotal(sheet, estilos, filaActual++,
                    "Total Efectivo", totalEfectivo, 2, 4);

            // Fila gran total
            XSSFRow rowGranTotal = sheet.createRow(filaActual + 1);
            crearCeldaTexto (rowGranTotal, 0, "TOTAL REGISTROS: " + pagos.size(), estilos.granTotal);
            for (int i = 1; i <= 3; i++) crearCeldaTexto(rowGranTotal, i, "", estilos.granTotal);
            crearCeldaMoneda(rowGranTotal, 4, totalGeneral, estilos.granTotal);
            for (int i = 5; i <= 7; i++) crearCeldaTexto(rowGranTotal, i, "", estilos.granTotal);

            for (int i = 0; i < cabeceras.length; i++) sheet.autoSizeColumn(i);
            sheet.setColumnWidth(0, 2500);
            sheet.createFreezePane(0, 3);

            // ── Hoja 2: Resumen por método ────────────────────────────
            XSSFSheet sheetResumen = workbook.createSheet("Resumen por Método");
            escribirResumenMetodos(sheetResumen, estilos,
                    totalYape, totalPlin, totalEfectivo, totalGeneral, pagos.size());

            log.info("Reporte ingresos generado — {} pagos, total S/{}", pagos.size(), totalGeneral);
            return workbookToBytes(workbook);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // REPORTE 3 — OCUPACIÓN DE CANCHAS
    // ════════════════════════════════════════════════════════════════════

    /**
     * Genera el Excel de ocupación con columnas:
     * Cancha | Tipo | Total Reservas | Horas Usadas | % Ocupación | Ingresos Generados
     */
    @Override
    @Transactional(readOnly = true)
    public byte[] generarReporteOcupacion() throws IOException {
        log.info("Generando reporte de ocupación de canchas");

        List<Object[]> datosHoras    = reservaRepository.findHorasUsadasPorCancha();
        List<Object[]> datosReservas = reservaRepository.findReservasPorCancha();

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {

            EstilosExcel estilos = new EstilosExcel(workbook);

            XSSFSheet sheet = workbook.createSheet("Ocupación Canchas");
            sheet.setDefaultColumnWidth(22);

            escribirTitulo(sheet, estilos,
                    "REPORTE DE OCUPACIÓN DE CANCHAS — MaxSport",
                    "Basado en reservas CONFIRMADAS y COMPLETADAS", 6);

            String[] cabeceras = {
                "Cancha", "Tipo", "Total Reservas",
                "Horas Usadas", "% Ocupación", "Categoría"
            };
            int filaActual = escribirCabeceras(sheet, estilos, cabeceras, 2);

            // Combinar los dos resultados por idCancha
            double totalHorasSistema = 0;
            int    totalReservasSistema = 0;

            for (Object[] fila : datosHoras) {
                Long   idCancha      = (Long)    fila[0];
                String nombreCancha  = (String)  fila[1];
                Long   minutosLong   = fila[2] != null ? ((Number) fila[2]).longValue() : 0L;
                double horasUsadas   = minutosLong / 60.0;

                // Buscar el total de reservas de esta cancha
                long totalReservas = datosReservas.stream()
                        .filter(d -> idCancha.equals(d[0]))
                        .mapToLong(d -> ((Number) d[2]).longValue())
                        .findFirst().orElse(0L);

                // % ocupación sobre el máximo teórico mensual
                double porcentaje = (horasUsadas / HORAS_MAX_MES) * 100.0;
                porcentaje = Math.min(porcentaje, 100.0); // cap a 100%

                // Categoría de ocupación
                String categoria = categorizarOcupacion(porcentaje);

                // Obtener tipo de cancha desde BD
                String tipoCancha = canchaRepository.findById(idCancha)
                        .map(c -> c.getTipo()).orElse("—");

                XSSFRow row = sheet.createRow(filaActual++);
                int col = 0;

                crearCeldaTexto (row, col++, nombreCancha,              estilos.datos);
                crearCeldaTexto (row, col++, tipoCancha,                estilos.datos);
                crearCeldaNumero(row, col++, totalReservas,             estilos.datos);

                // Horas con 1 decimal
                XSSFCell celdaHoras = row.createCell(col++);
                celdaHoras.setCellValue(Math.round(horasUsadas * 10.0) / 10.0);
                celdaHoras.setCellStyle(estilos.decimal);

                // Porcentaje con estilo de barra visual
                crearCeldaPorcentaje(row, col++, porcentaje, estilos, workbook);
                crearCeldaCategoria(row, col,    categoria,  estilos, workbook);

                totalHorasSistema    += horasUsadas;
                totalReservasSistema += totalReservas;
            }

            // Fila de totales
            filaActual++;
            XSSFRow rowTotal = sheet.createRow(filaActual);
            crearCeldaTexto(rowTotal, 0, "TOTALES DEL SISTEMA", estilos.granTotal);
            crearCeldaTexto(rowTotal, 1, "", estilos.granTotal);
            crearCeldaNumero(rowTotal, 2, totalReservasSistema, estilos.granTotal);

            XSSFCell celdaTotalHoras = rowTotal.createCell(3);
            celdaTotalHoras.setCellValue(Math.round(totalHorasSistema * 10.0) / 10.0);
            celdaTotalHoras.setCellStyle(estilos.granTotal);

            crearCeldaTexto(rowTotal, 4, "", estilos.granTotal);
            crearCeldaTexto(rowTotal, 5, "", estilos.granTotal);

            // Nota explicativa
            filaActual += 2;
            XSSFRow rowNota = sheet.createRow(filaActual);
            XSSFCell celdaNota = rowNota.createCell(0);
            celdaNota.setCellValue("* % Ocupación calculado sobre " + (int)HORAS_MAX_MES +
                    " horas máximas/mes por cancha (30 días × 14 horas)");
            celdaNota.setCellStyle(estilos.nota);

            for (int i = 0; i < cabeceras.length; i++) sheet.autoSizeColumn(i);
            sheet.createFreezePane(0, 3);

            log.info("Reporte ocupación generado — {} canchas", datosHoras.size());
            return workbookToBytes(workbook);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — HELPERS DE DATOS
    // ════════════════════════════════════════════════════════════════════

    private List<Reserva> obtenerReservasFiltradas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null) {
            LocalDateTime inicio = desde.atStartOfDay();
            LocalDateTime fin    = hasta.atTime(23, 59, 59);
            return reservaRepository.findReservasPorPeriodo(inicio, fin);
        }
        return reservaRepository.findAllOrderByFechaInicioDesc();
    }

    private List<Pago> obtenerPagosFiltrados(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null) {
            LocalDateTime inicio = desde.atStartOfDay();
            LocalDateTime fin    = hasta.atTime(23, 59, 59);
            return pagoRepository.findPagadosPorPeriodoConReserva(inicio, fin);
        }
        return pagoRepository.findAllConReserva();
    }

    private BigDecimal calcularMonto(Reserva r) {
        long minutos = ChronoUnit.MINUTES.between(r.getFechaInicio(), r.getFechaFin());
        BigDecimal horas = BigDecimal.valueOf(minutos)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return r.getCancha().getPrecioHora().multiply(horas).setScale(2, RoundingMode.HALF_UP);
    }

    private String categorizarOcupacion(double pct) {
        if (pct >= 80) return "Alta";
        if (pct >= 50) return "Media";
        if (pct >= 20) return "Baja";
        return "Muy baja";
    }

    private String construirSubtitulo(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null) {
            return "Período: " + desde.format(FMT_FECHA) + " al " + hasta.format(FMT_FECHA);
        }
        return "Generado el: " + LocalDate.now().format(FMT_FECHA);
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — ESCRITURA EXCEL
    // ════════════════════════════════════════════════════════════════════

    /** Escribe el bloque título (fila 0) + subtítulo (fila 1) con celdas combinadas. */
    private void escribirTitulo(XSSFSheet sheet, EstilosExcel estilos,
                                 String titulo, String subtitulo, int numCols) {
        // Fila 0 — Título principal
        XSSFRow rowTitulo = sheet.createRow(0);
        rowTitulo.setHeightInPoints(30);
        XSSFCell celdaTitulo = rowTitulo.createCell(0);
        celdaTitulo.setCellValue(titulo);
        celdaTitulo.setCellStyle(estilos.titulo);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, numCols - 1));

        // Fila 1 — Subtítulo / período
        XSSFRow rowSub = sheet.createRow(1);
        rowSub.setHeightInPoints(18);
        XSSFCell celdaSub = rowSub.createCell(0);
        celdaSub.setCellValue(subtitulo);
        celdaSub.setCellStyle(estilos.subtitulo);
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, numCols - 1));
    }

    /** Escribe la fila de cabeceras y retorna el índice de la siguiente fila. */
    private int escribirCabeceras(XSSFSheet sheet, EstilosExcel estilos,
                                   String[] cabeceras, int fila) {
        XSSFRow row = sheet.createRow(fila);
        row.setHeightInPoints(22);
        for (int i = 0; i < cabeceras.length; i++) {
            XSSFCell cell = row.createCell(i);
            cell.setCellValue(cabeceras[i]);
            cell.setCellStyle(estilos.cabecera);
        }
        return fila + 1;
    }

    /** Escribe una fila de subtotal (texto en col. labelCol, monto en col. montoCol). */
    private void escribirFilaTotal(XSSFSheet sheet, EstilosExcel estilos,
                                    int fila, String label,
                                    BigDecimal monto, int labelCol, int montoCol) {
        XSSFRow row = sheet.createRow(fila);
        for (int i = 0; i <= montoCol; i++) {
            XSSFCell cell = row.createCell(i);
            cell.setCellStyle(estilos.total);
            if (i == labelCol) cell.setCellValue(label);
        }
        crearCeldaMoneda(row, montoCol, monto, estilos.total);
    }

    /** Genera la hoja resumen de métodos de pago con tabla y totales. */
    private void escribirResumenMetodos(XSSFSheet sheet, EstilosExcel estilos,
                                         BigDecimal yape, BigDecimal plin,
                                         BigDecimal efectivo, BigDecimal total, int totalRegistros) {
        sheet.setDefaultColumnWidth(24);

        escribirTitulo(sheet, estilos, "RESUMEN POR MÉTODO DE PAGO", "", 3);

        String[] cab = { "Método de Pago", "Total Recaudado (S/)", "% del Total" };
        int fila = escribirCabeceras(sheet, estilos, cab, 2);

        BigDecimal[] montos  = { yape, plin, efectivo };
        String[]     nombres = { "Yape", "Plin", "Efectivo" };

        for (int i = 0; i < nombres.length; i++) {
            XSSFRow row = sheet.createRow(fila++);
            crearCeldaTexto(row, 0, nombres[i], estilos.datos);
            crearCeldaMoneda(row, 1, montos[i], estilos.datos);
            double pct = total.compareTo(BigDecimal.ZERO) > 0
                    ? montos[i].divide(total, 4, RoundingMode.HALF_UP).doubleValue() * 100
                    : 0.0;
            XSSFCell cPct = row.createCell(2);
            cPct.setCellValue(Math.round(pct * 10.0) / 10.0);
            cPct.setCellStyle(estilos.decimal);
        }

        fila++;
        XSSFRow rowTotal = sheet.createRow(fila);
        crearCeldaTexto(rowTotal, 0, "TOTAL (" + totalRegistros + " pagos)", estilos.granTotal);
        crearCeldaMoneda(rowTotal, 1, total, estilos.granTotal);
        crearCeldaTexto(rowTotal, 2, "100%", estilos.granTotal);

        for (int i = 0; i < 3; i++) sheet.autoSizeColumn(i);
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — CREACIÓN DE CELDAS
    // ════════════════════════════════════════════════════════════════════

    private void crearCeldaTexto(XSSFRow row, int col, String valor, XSSFCellStyle estilo) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(valor != null ? valor : "—");
        cell.setCellStyle(estilo);
    }

    private void crearCeldaNumero(XSSFRow row, int col, Number valor, XSSFCellStyle estilo) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(valor != null ? valor.doubleValue() : 0);
        cell.setCellStyle(estilo);
    }

    private void crearCeldaMoneda(XSSFRow row, int col, BigDecimal valor, XSSFCellStyle base) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(valor != null ? valor.doubleValue() : 0.0);
        cell.setCellStyle(base); // el formato moneda está en EstilosExcel.moneda
        // Nota: se puede usar base o estilos.moneda según el contexto
    }

    /** Celda de Estado de Reserva con color de fondo según valor. */
    private void crearCeldaEstado(XSSFRow row, int col, String estado,
                                   EstilosExcel estilos, XSSFWorkbook wb) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(estado);
        cell.setCellStyle(estiloSegunEstadoReserva(estado, estilos, wb));
    }

    /** Celda de Estado de Pago con color de fondo. */
    private void crearCeldaEstadoPago(XSSFRow row, int col, String estado,
                                       EstilosExcel estilos, XSSFWorkbook wb) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(estado);
        cell.setCellStyle(estiloSegunEstadoPago(estado, estilos, wb));
    }

    /** Celda de porcentaje con color de fondo según rango. */
    private void crearCeldaPorcentaje(XSSFRow row, int col, double pct,
                                       EstilosExcel estilos, XSSFWorkbook wb) {
        XSSFCell cell = row.createCell(col);
        double redondeado = Math.round(pct * 10.0) / 10.0;
        cell.setCellValue(redondeado + "%");
        cell.setCellStyle(estiloSegunPorcentaje(pct, wb));
    }

    /** Celda de categoría de ocupación con color. */
    private void crearCeldaCategoria(XSSFRow row, int col, String cat,
                                      EstilosExcel estilos, XSSFWorkbook wb) {
        XSSFCell cell = row.createCell(col);
        cell.setCellValue(cat);
        cell.setCellStyle(estiloSegunCategoria(cat, wb));
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTODOS PRIVADOS — ESTILOS DINÁMICOS POR VALOR
    // ════════════════════════════════════════════════════════════════════

    private XSSFCellStyle estiloSegunEstadoReserva(String estado, EstilosExcel e, XSSFWorkbook wb) {
        XSSFCellStyle s = clonarEstiloBase(e.datos, wb);
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setFont(fuenteNegrita(wb, 10, false));
        byte[] rgb = switch (estado) {
            case "CONFIRMADA"  -> new byte[]{(byte)34,  (byte)197, (byte)94};  // verde
            case "CANCELADA"   -> new byte[]{(byte)239, (byte)68,  (byte)68};  // rojo
            case "COMPLETADA"  -> new byte[]{(byte)59,  (byte)130, (byte)246}; // azul
            default            -> new byte[]{(byte)234, (byte)179, (byte)8};   // amarillo (PENDIENTE)
        };
        s.setFillForegroundColor(new XSSFColor(rgb, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private XSSFCellStyle estiloSegunEstadoPago(String estado, EstilosExcel e, XSSFWorkbook wb) {
        XSSFCellStyle s = clonarEstiloBase(e.datos, wb);
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setFont(fuenteNegrita(wb, 10, false));
        byte[] rgb = switch (estado) {
            case "PAGADO"      -> new byte[]{(byte)34,  (byte)197, (byte)94};
            case "RECHAZADO"   -> new byte[]{(byte)239, (byte)68,  (byte)68};
            case "REEMBOLSADO" -> new byte[]{(byte)99,  (byte)102, (byte)241};
            default            -> new byte[]{(byte)234, (byte)179, (byte)8};
        };
        s.setFillForegroundColor(new XSSFColor(rgb, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private XSSFCellStyle estiloSegunPorcentaje(double pct, XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
        s.setFont(fuenteNegrita(wb, 10, false));
        byte[] rgb = pct >= 80  ? new byte[]{(byte)239,(byte)68,(byte)68}   // rojo
                   : pct >= 50  ? new byte[]{(byte)234,(byte)179,(byte)8}   // naranja
                   : pct >= 20  ? new byte[]{(byte)34,(byte)197,(byte)94}   // verde
                   :              new byte[]{(byte)148,(byte)163,(byte)184}; // gris
        s.setFillForegroundColor(new XSSFColor(rgb, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private XSSFCellStyle estiloSegunCategoria(String cat, XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
        byte[] rgb = switch (cat) {
            case "Alta"     -> new byte[]{(byte)239,(byte)68,(byte)68};
            case "Media"    -> new byte[]{(byte)234,(byte)179,(byte)8};
            case "Baja"     -> new byte[]{(byte)34,(byte)197,(byte)94};
            default         -> new byte[]{(byte)203,(byte)213,(byte)225};
        };
        s.setFillForegroundColor(new XSSFColor(rgb, null));
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private XSSFCellStyle clonarEstiloBase(XSSFCellStyle base, XSSFWorkbook wb) {
        XSSFCellStyle s = wb.createCellStyle();
        s.cloneStyleFrom(base);
        return s;
    }

    private XSSFFont fuenteNegrita(XSSFWorkbook wb, int tamano, boolean blanca) {
        XSSFFont f = wb.createFont();
        f.setBold(true);
        f.setFontHeightInPoints((short) tamano);
        if (blanca) f.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));
        return f;
    }

    /** Vuelca el workbook a byte[]. Siempre se llama dentro de un try-with-resources. */
    private byte[] workbookToBytes(XSSFWorkbook workbook) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            workbook.write(baos);
            return baos.toByteArray();
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // CLASE INTERNA — ESTILOS REUTILIZABLES
    // ════════════════════════════════════════════════════════════════════

    /**
     * EstilosExcel
     * ──────────────────────────────────────────────────────────────────
     * Centraliza la creación de estilos POI para reutilizarlos en toda
     * la hoja sin crear objetos duplicados.
     *
     * IMPORTANTE: POI tiene un límite de ~64,000 estilos únicos por workbook.
     * Reutilizar instancias es obligatorio para reportes con muchas filas.
     */
    private static class EstilosExcel {

        final XSSFCellStyle titulo;
        final XSSFCellStyle subtitulo;
        final XSSFCellStyle cabecera;
        final XSSFCellStyle datos;
        final XSSFCellStyle total;
        final XSSFCellStyle granTotal;
        final XSSFCellStyle decimal;
        final XSSFCellStyle nota;

        EstilosExcel(XSSFWorkbook wb) {

            // ── Fuentes ─────────────────────────────────────────────
            XSSFFont fTitulo   = wb.createFont();
            fTitulo.setBold(true);
            fTitulo.setFontHeightInPoints((short) 16);
            fTitulo.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            XSSFFont fSubtitulo = wb.createFont();
            fSubtitulo.setItalic(true);
            fSubtitulo.setFontHeightInPoints((short) 10);
            fSubtitulo.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            XSSFFont fCabecera = wb.createFont();
            fCabecera.setBold(true);
            fCabecera.setFontHeightInPoints((short) 11);
            fCabecera.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            XSSFFont fDatos    = wb.createFont();
            fDatos.setFontHeightInPoints((short) 10);

            XSSFFont fTotal    = wb.createFont();
            fTotal.setBold(true);
            fTotal.setFontHeightInPoints((short) 10);

            XSSFFont fNota     = wb.createFont();
            fNota.setItalic(true);
            fNota.setFontHeightInPoints((short) 9);
            fNota.setColor(new XSSFColor(new byte[]{(byte)100,(byte)116,(byte)139}, null));

            // ── Formato de número moneda ─────────────────────────────
            DataFormat format   = wb.createDataFormat();
            short fmtMoneda     = format.getFormat("#,##0.00");
            short fmtDecimal    = format.getFormat("0.0");

            // ── Color azul corporativo (header) ──────────────────────
            // #0f3460 = R:15 G:52 B:96
            byte[] azulOscuro = {(byte)15, (byte)52, (byte)96};
            // #1e4d8c = un tono un poco más claro para totales
            byte[] azulMedio  = {(byte)30, (byte)77, (byte)140};
            // #f8fafc = gris muy claro para filas alternas
            byte[] grisClaro  = {(byte)241,(byte)245,(byte)249};
            // #1e293b = azul muy oscuro para gran total
            byte[] azulOscuro2 = {(byte)15,(byte)23,(byte)42};

            // ── titulo ───────────────────────────────────────────────
            titulo = wb.createCellStyle();
            titulo.setFont(fTitulo);
            titulo.setAlignment(HorizontalAlignment.CENTER);
            titulo.setVerticalAlignment(VerticalAlignment.CENTER);
            titulo.setFillForegroundColor(new XSSFColor(azulOscuro, null));
            titulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // ── subtitulo ────────────────────────────────────────────
            subtitulo = wb.createCellStyle();
            subtitulo.setFont(fSubtitulo);
            subtitulo.setAlignment(HorizontalAlignment.CENTER);
            subtitulo.setFillForegroundColor(new XSSFColor(azulMedio, null));
            subtitulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // ── cabecera ─────────────────────────────────────────────
            cabecera = wb.createCellStyle();
            cabecera.setFont(fCabecera);
            cabecera.setAlignment(HorizontalAlignment.CENTER);
            cabecera.setVerticalAlignment(VerticalAlignment.CENTER);
            cabecera.setFillForegroundColor(new XSSFColor(azulOscuro, null));
            cabecera.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cabecera.setBorderTop(BorderStyle.MEDIUM);
            cabecera.setBorderBottom(BorderStyle.MEDIUM);
            cabecera.setBorderLeft(BorderStyle.THIN);
            cabecera.setBorderRight(BorderStyle.THIN);
            cabecera.setWrapText(true);

            // ── datos ────────────────────────────────────────────────
            datos = wb.createCellStyle();
            datos.setFont(fDatos);
            datos.setBorderTop(BorderStyle.THIN);
            datos.setBorderBottom(BorderStyle.THIN);
            datos.setBorderLeft(BorderStyle.THIN);
            datos.setBorderRight(BorderStyle.THIN);
            datos.setVerticalAlignment(VerticalAlignment.CENTER);

            // ── total (subtotal por método) ──────────────────────────
            total = wb.createCellStyle();
            total.setFont(fTotal);
            total.setFillForegroundColor(new XSSFColor(grisClaro, null));
            total.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            total.setBorderTop(BorderStyle.MEDIUM);
            total.setBorderBottom(BorderStyle.THIN);
            total.setBorderLeft(BorderStyle.THIN);
            total.setBorderRight(BorderStyle.THIN);
            total.setDataFormat(fmtMoneda);

            // ── granTotal ────────────────────────────────────────────
            XSSFFont fGranTotal = wb.createFont();
            fGranTotal.setBold(true);
            fGranTotal.setFontHeightInPoints((short) 11);
            fGranTotal.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));

            granTotal = wb.createCellStyle();
            granTotal.setFont(fGranTotal);
            granTotal.setFillForegroundColor(new XSSFColor(azulOscuro2, null));
            granTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            granTotal.setBorderTop(BorderStyle.MEDIUM);
            granTotal.setBorderBottom(BorderStyle.MEDIUM);
            granTotal.setBorderLeft(BorderStyle.THIN);
            granTotal.setBorderRight(BorderStyle.THIN);
            granTotal.setDataFormat(fmtMoneda);

            // ── decimal (1 cifra decimal) ────────────────────────────
            decimal = wb.createCellStyle();
            decimal.setFont(fDatos);
            decimal.setAlignment(HorizontalAlignment.RIGHT);
            decimal.setBorderTop(BorderStyle.THIN);
            decimal.setBorderBottom(BorderStyle.THIN);
            decimal.setBorderLeft(BorderStyle.THIN);
            decimal.setBorderRight(BorderStyle.THIN);
            decimal.setDataFormat(fmtDecimal);

            // ── nota ─────────────────────────────────────────────────
            nota = wb.createCellStyle();
            nota.setFont(fNota);
        }
    }
}
