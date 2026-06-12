package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Cancha;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para la entidad Cancha.
 *
 * Hereda de JpaRepository<Cancha, Long>:
 *  - Cancha → tipo de la entidad
 *  - Long   → tipo de la clave primaria (id_cancha)
 */
@Repository
public interface CanchaRepository extends JpaRepository<Cancha, Long> {

    /**
     * Lista todas las canchas activas.
     * Usada en la página principal para mostrar canchas disponibles.
     *
     * SQL: SELECT * FROM canchas WHERE activo = 1
     *
     * @return lista de canchas activas
     */
    List<Cancha> findByActivoTrue();

    long countByActivoTrue();

    /**
     * Lista canchas por tipo de deporte.
     * Útil para filtrar por categoría en la búsqueda.
     *
     * SQL: SELECT * FROM canchas WHERE tipo = ? AND activo = 1
     *
     * @param tipo tipo de cancha. Ej: "FUTBOL", "TENNIS"
     * @return lista de canchas activas del tipo dado
     */
    List<Cancha> findByTipoAndActivoTrue(String tipo);

    /**
     * Busca canchas cuyo nombre contiene el texto dado.
     * Facilita el buscador del catálogo de canchas.
     *
     * @param nombre texto parcial del nombre
     * @return lista de canchas que coinciden
     */
    List<Cancha> findByNombreContainingIgnoreCase(String nombre);

    /**
     * Lista los tipos de deporte distintos registrados.
     * Usado para poblar el filtro de categorías en la UI.
     *
     * JPQL: SELECT DISTINCT c.tipo FROM Cancha c WHERE c.activo = true
     */
    @org.springframework.data.jpa.repository.Query(
        "SELECT DISTINCT c.tipo FROM Cancha c WHERE c.activo = true ORDER BY c.tipo")
    List<String> findTiposDistintos();
}
