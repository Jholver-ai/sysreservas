package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Cancha;
import com.maxsport.reservas.model.EstadoReserva;
import com.maxsport.reservas.model.Reserva;
import com.maxsport.reservas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA para la entidad Reserva.
 *
 * Hereda de JpaRepository<Reserva, Long>:
 *  - Reserva → tipo de la entidad
 *  - Long    → tipo de la clave primaria (id_reserva)
 */
@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /**
     * Lista todas las reservas de un usuario, ordenadas de más reciente a más antigua.
     * Usado en "Mis Reservas" del cliente.
     *
     * @param usuario usuario autenticado
     * @return lista de reservas del usuario
     */
    List<Reserva> findByUsuarioOrderByFechaInicioDesc(Usuario usuario);

    /**
     * Lista reservas de un usuario filtradas por estado.
     * Útil para mostrar solo las reservas activas o historial.
     *
     * @param usuario usuario autenticado
     * @param estado  estado a filtrar
     */
    List<Reserva> findByUsuarioAndEstado(Usuario usuario, EstadoReserva estado);

    /**
     * Lista todas las reservas de una cancha en un rango de fechas.
     * Usada para verificar disponibilidad y generar reportes.
     *
     * @param cancha  cancha a consultar
     * @param inicio  fecha/hora de inicio del rango
     * @param fin     fecha/hora de fin del rango
     */
    List<Reserva> findByCanchaAndFechaInicioBetween(
            Cancha cancha, LocalDateTime inicio, LocalDateTime fin);

    /**
     * Verifica si existe alguna reserva confirmada que se solape con
     * el rango fecha/hora solicitado para la misma cancha.
     *
     * Condición de solapamiento: inicio1 < fin2 AND fin1 > inicio2
     * Solo considera reservas PENDIENTES o CONFIRMADAS (no canceladas).
     *
     * @param cancha       cancha a verificar
     * @param fechaInicio  inicio del nuevo rango
     * @param fechaFin     fin del nuevo rango
     * @return true si existe conflicto
     */
    @Query("SELECT COUNT(r) > 0 FROM Reserva r " +
           "WHERE r.cancha = :cancha " +
           "AND r.estado IN ('PENDIENTE', 'CONFIRMADA') " +
           "AND r.fechaInicio < :fechaFin " +
           "AND r.fechaFin > :fechaInicio")
    boolean existeConflicto(
            @Param("cancha")      Cancha cancha,
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin")    LocalDateTime fechaFin);

    /**
     * Lista las últimas N reservas del sistema.
     * Usada en el dashboard del administrador.
     *
     * @param estado estado de las reservas a mostrar
     * @return lista de reservas recientes
     */
    List<Reserva> findTop10ByEstadoOrderByFechaInicioDesc(EstadoReserva estado);

    /**
     * Lista TODAS las reservas por estado, ordenadas de más reciente a más antigua.
     */
    List<Reserva> findByEstadoOrderByFechaInicioDesc(EstadoReserva estado);

    /**
     * Conteo de reservas por estado.
     * Útil para las estadísticas del dashboard.
     *
     * @param estado estado a contar
     * @return número de reservas con ese estado
     */
    long countByEstado(EstadoReserva estado);

    /**
     * Lista todas las reservas en un rango de fechas.
     * Usado para generar reportes mensuales/semanales.
     *
     * @param inicio fecha/hora de inicio del rango
     * @param fin    fecha/hora de fin del rango
     * @return lista de reservas en el período
     */
    @Query("SELECT r FROM Reserva r WHERE r.fechaInicio BETWEEN :inicio AND :fin " +
           "ORDER BY r.fechaInicio DESC")
    List<Reserva> findReservasPorPeriodo(
            @Param("inicio") LocalDateTime inicio,
            @Param("fin")    LocalDateTime fin);

    /**
     * Lista todas las reservas del sistema ordenadas por fecha.
     * Usado por el reporte completo de reservas.
     */
    @Query("SELECT r FROM Reserva r ORDER BY r.fechaInicio DESC")
    List<Reserva> findAllOrderByFechaInicioDesc();

    /**
     * Calcula el total de horas reservadas por cancha.
     * Retorna [idCancha, nombreCancha, totalMinutos].
     * Solo considera reservas CONFIRMADAS o COMPLETADAS.
     */
    @Query("SELECT r.cancha.idCancha, r.cancha.nombre, " +
           "SUM(FUNCTION('TIMESTAMPDIFF', MINUTE, r.fechaInicio, r.fechaFin)) " +
           "FROM Reserva r " +
           "WHERE r.estado IN ('CONFIRMADA', 'COMPLETADA') " +
           "GROUP BY r.cancha.idCancha, r.cancha.nombre " +
           "ORDER BY r.cancha.nombre")
    List<Object[]> findHorasUsadasPorCancha();

    /**
     * Cuenta el total de reservas activas (CONFIRMADAS + COMPLETADAS) por cancha.
     * Retorna [idCancha, nombreCancha, totalReservas].
     */
    @Query("SELECT r.cancha.idCancha, r.cancha.nombre, COUNT(r) " +
           "FROM Reserva r " +
           "WHERE r.estado IN ('CONFIRMADA', 'COMPLETADA') " +
           "GROUP BY r.cancha.idCancha, r.cancha.nombre " +
           "ORDER BY COUNT(r) DESC")
    List<Object[]> findReservasPorCancha();
}
