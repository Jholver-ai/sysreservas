package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Pago;
import com.maxsport.reservas.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la entidad Pago.
 *
 * Hereda de JpaRepository<Pago, Long>:
 *  - Pago → tipo de la entidad
 *  - Long → tipo de la clave primaria (id_pago)
 */
@Repository
public interface PagoRepository extends JpaRepository<Pago, Long> {

    /**
     * Busca el pago asociado a una reserva específica.
     * Relación 1 a 1: cada reserva tiene como máximo un pago.
     *
     * @param reserva la reserva asociada al pago
     * @return Optional<Pago> — vacío si aún no se procesó el pago
     */
    Optional<Pago> findByReserva(Reserva reserva);

    /**
     * Lista pagos filtrados por estado.
     * Ej: obtener todos los pagos "PENDIENTE" para procesarlos.
     *
     * @param estadoPago estado del pago ("PENDIENTE", "COMPLETADO", etc.)
     * @return lista de pagos con ese estado
     */
    List<Pago> findByEstadoPago(String estadoPago);

    /**
     * Lista pagos filtrados por método de pago.
     * Útil para reportes de recaudación por canal.
     *
     * @param metodoPago método de pago. Ej: "TARJETA", "YAPE"
     * @return lista de pagos con ese método
     */
    List<Pago> findByMetodoPago(String metodoPago);

    /**
     * Calcula el total de ingresos en un rango de fechas.
     * Solo suma los pagos con estado "COMPLETADO".
     * Usado para el reporte de ingresos del administrador.
     *
     * JPQL con función agregada SUM + COALESCE (evita null si no hay registros).
     *
     * @param inicio fecha/hora de inicio del período
     * @param fin    fecha/hora de fin del período
     * @return monto total recaudado en el período
     */
    @Query("SELECT COALESCE(SUM(p.monto), 0) FROM Pago p " +
           "WHERE p.estadoPago = 'COMPLETADO' " +
           "AND p.fechaPago BETWEEN :inicio AND :fin")
    BigDecimal sumMontoByPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin")    LocalDateTime fin);

    /**
     * Lista los pagos completados en un período.
     * Para el reporte detallado de transacciones.
     *
     * @param inicio fecha/hora de inicio del período
     * @param fin    fecha/hora de fin del período
     * @return lista de pagos completados en el período
     */
    @Query("SELECT p FROM Pago p WHERE p.estadoPago = 'COMPLETADO' " +
           "AND p.fechaPago BETWEEN :inicio AND :fin " +
           "ORDER BY p.fechaPago DESC")
    List<Pago> findPagosCompletadosPorPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin")    LocalDateTime fin);

    /**
     * Lista TODOS los pagos con su reserva cargada (JOIN FETCH evita N+1).
     * Usado por el reporte de ingresos completo.
     */
    @Query("SELECT p FROM Pago p JOIN FETCH p.reserva r " +
           "JOIN FETCH r.cancha JOIN FETCH r.usuario " +
           "ORDER BY p.fechaPago DESC")
    List<Pago> findAllConReserva();

    /**
     * Lista pagos PAGADOS de un período con JOIN FETCH.
     * Usado por el reporte de ingresos por período.
     */
    @Query("SELECT p FROM Pago p JOIN FETCH p.reserva r " +
           "JOIN FETCH r.cancha JOIN FETCH r.usuario " +
           "WHERE p.estadoPago = 'PAGADO' " +
           "AND p.fechaPago BETWEEN :inicio AND :fin " +
           "ORDER BY p.fechaPago DESC")
    List<Pago> findPagadosPorPeriodoConReserva(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin")    LocalDateTime fin);

    /**
     * Total recaudado agrupado por método de pago.
     * Retorna [metodoPago, totalMonto, cantidadPagos].
     */
    @Query("SELECT p.metodoPago, SUM(p.monto), COUNT(p) " +
           "FROM Pago p WHERE p.estadoPago = 'PAGADO' " +
           "GROUP BY p.metodoPago ORDER BY SUM(p.monto) DESC")
    List<Object[]> findTotalesPorMetodoPago();
}
