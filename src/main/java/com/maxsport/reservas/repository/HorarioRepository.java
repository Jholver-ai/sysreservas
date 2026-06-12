package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Cancha;
import com.maxsport.reservas.model.Horario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Repositorio JPA para la entidad Horario.
 *
 * Hereda de JpaRepository<Horario, Long>:
 *  - Horario → tipo de la entidad
 *  - Long    → tipo de la clave primaria (id_horario)
 */
@Repository
public interface HorarioRepository extends JpaRepository<Horario, Long> {

    /**
     * Lista los horarios disponibles de una cancha en una fecha.
     * Método central para el proceso de reserva.
     *
     * SQL: SELECT * FROM horarios
     *      WHERE id_cancha = ? AND fecha = ? AND disponible = 1
     *
     * @param cancha cancha a consultar
     * @param fecha  fecha deseada
     * @return lista de horarios disponibles ordenados por hora de inicio
     */
    List<Horario> findByCanchaAndFechaAndDisponibleTrueOrderByHoraInicio(
            Cancha cancha, LocalDate fecha);

    /**
     * Lista todos los horarios de una cancha en una fecha (disponibles y no).
     * Útil para el panel de administración.
     *
     * @param cancha cancha a consultar
     * @param fecha  fecha a consultar
     * @return todos los horarios del día para esa cancha
     */
    List<Horario> findByCanchaAndFechaOrderByHoraInicio(Cancha cancha, LocalDate fecha);

    /**
     * Lista los horarios de una cancha en un rango de fechas.
     * Usado para la vista de calendario semanal.
     *
     * JPQL: SELECT h FROM Horario h WHERE h.cancha = :cancha
     *       AND h.fecha BETWEEN :inicio AND :fin
     *       ORDER BY h.fecha, h.horaInicio
     *
     * @param cancha  cancha a consultar
     * @param inicio  fecha de inicio del rango
     * @param fin     fecha de fin del rango
     */
    @Query("SELECT h FROM Horario h WHERE h.cancha = :cancha " +
           "AND h.fecha BETWEEN :inicio AND :fin " +
           "ORDER BY h.fecha, h.horaInicio")
    List<Horario> findByCanchaAndRangoDeFechas(
            @Param("cancha") Cancha cancha,
            @Param("inicio") LocalDate inicio,
            @Param("fin")    LocalDate fin);

    /**
     * Verifica si ya existe un horario solapado para la misma cancha y fecha.
     * Previene la creación de horarios con conflicto de tiempo.
     *
     * Condición de solapamiento: inicio1 < fin2 AND fin1 > inicio2
     *
     * @param cancha      cancha a verificar
     * @param fecha       fecha del bloque
     * @param horaInicio  hora de inicio del nuevo bloque
     * @param horaFin     hora de fin del nuevo bloque
     * @return true si existe conflicto
     */
    @Query("SELECT COUNT(h) > 0 FROM Horario h WHERE h.cancha = :cancha " +
           "AND h.fecha = :fecha " +
           "AND h.horaInicio < :horaFin AND h.horaFin > :horaInicio")
    boolean existeSolapamiento(
            @Param("cancha")      Cancha cancha,
            @Param("fecha")       LocalDate fecha,
            @Param("horaInicio")  LocalTime horaInicio,
            @Param("horaFin")     LocalTime horaFin);

    /**
     * Marca un horario como no disponible (ocupado).
     * Se llama al confirmar una reserva.
     * @Modifying indica que es una operación de escritura (UPDATE/DELETE).
     *
     * @param idHorario id del horario a marcar
     */
    @Modifying
    @Query("UPDATE Horario h SET h.disponible = false WHERE h.idHorario = :idHorario")
    void marcarComoNoDisponible(@Param("idHorario") Long idHorario);

    /**
     * Libera un horario (vuelve a estar disponible).
     * Se llama al cancelar una reserva.
     *
     * @param idHorario id del horario a liberar
     */
    @Modifying
    @Query("UPDATE Horario h SET h.disponible = true WHERE h.idHorario = :idHorario")
    void marcarComoDisponible(@Param("idHorario") Long idHorario);
}
