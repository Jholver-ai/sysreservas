package com.maxsport.reservas.service;

import java.io.IOException;
import java.time.LocalDate;

/**
 * ReporteService — Contrato de la capa de negocio para Reportes Excel.
 * ─────────────────────────────────────────────────────────────────────────
 * Cada método retorna un byte[] con el contenido binario del archivo .xlsx.
 * El controlador lo envuelve en un ResponseEntity<byte[]> con los headers
 * Content-Disposition: attachment y Content-Type: application/xlsx
 * para que el navegador lo descargue directamente.
 *
 * REPORTES DISPONIBLES:
 *   1. generarReporteReservas()  → todas las reservas del sistema
 *   2. generarReporteIngresos()  → pagos con monto y método de pago
 *   3. generarReporteOcupacion() → horas usadas y % por cancha
 * ─────────────────────────────────────────────────────────────────────────
 */
public interface ReporteService {

    /**
     * Reporte 1 — Reservas.
     *
     * Columnas: ID | Cliente | Cancha | Fecha | Hora Inicio | Hora Fin | Estado
     *
     * Si se proporcionan fechas, filtra el período. Si son null, incluye todo.
     *
     * @param desde fecha de inicio del filtro (inclusive), null = sin límite
     * @param hasta fecha de fin del filtro (inclusive), null = sin límite
     * @return bytes del archivo .xlsx listo para descargar
     */
    byte[] generarReporteReservas(LocalDate desde, LocalDate hasta) throws IOException;

    /**
     * Reporte 2 — Ingresos.
     *
     * Columnas: ID Pago | Reserva | Cliente | Cancha | Monto | Método Pago |
     *           Estado Pago | Fecha Pago
     * Fila de totales al final con suma por método de pago.
     *
     * @param desde fecha de inicio del filtro, null = sin límite
     * @param hasta fecha de fin del filtro, null = sin límite
     * @return bytes del archivo .xlsx
     */
    byte[] generarReporteIngresos(LocalDate desde, LocalDate hasta) throws IOException;

    /**
     * Reporte 3 — Ocupación de canchas.
     *
     * Columnas: Cancha | Tipo | Horas Usadas | Total Reservas | % Ocupación
     * Calcula el porcentaje sobre el máximo teórico de horas disponibles.
     *
     * @return bytes del archivo .xlsx
     */
    byte[] generarReporteOcupacion() throws IOException;
}
