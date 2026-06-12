package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Reporte;
import com.maxsport.reservas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio JPA para la entidad Reporte.
 *
 * Hereda de JpaRepository<Reporte, Long>:
 *  - Reporte → tipo de la entidad
 *  - Long    → tipo de la clave primaria (id_reporte)
 */
@Repository
public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    /**
     * Lista los reportes generados por un administrador específico,
     * ordenados del más reciente al más antiguo.
     *
     * @param generadoPor usuario administrador que generó los reportes
     * @return lista de reportes de ese usuario
     */
    List<Reporte> findByGeneradoPorOrderByFechaDesc(Usuario generadoPor);

    /**
     * Lista los últimos 20 reportes del sistema.
     * Para el historial de reportes en el panel admin.
     *
     * @return lista de reportes recientes
     */
    List<Reporte> findTop20ByOrderByFechaDesc();

    /**
     * Lista reportes por tipo.
     * Ej: obtener todos los reportes de tipo "INGRESOS_MES".
     *
     * @param tipo tipo de reporte
     * @return lista de reportes de ese tipo
     */
    List<Reporte> findByTipoOrderByFechaDesc(String tipo);

    /**
     * Lista reportes generados en un rango de fechas.
     *
     * @param inicio fecha/hora de inicio
     * @param fin    fecha/hora de fin
     * @return lista de reportes del período
     */
    List<Reporte> findByFechaBetweenOrderByFechaDesc(
            LocalDateTime inicio, LocalDateTime fin);
}
