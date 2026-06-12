package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio JPA para la entidad Rol.
 *
 * Hereda de JpaRepository<Rol, Long>:
 *  - Rol  → tipo de la entidad
 *  - Long → tipo de la clave primaria (id_rol)
 *
 * Spring Data JPA genera la implementación en tiempo de ejecución.
 * Solo se declaran los métodos de consulta adicionales necesarios.
 */
@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    /**
     * Busca un rol por su nombre.
     * Usado en la configuración de seguridad para asignar roles.
     *
     * Equivalente SQL: SELECT * FROM roles WHERE nombre = ?
     *
     * @param nombre Ej: "ROLE_ADMIN", "ROLE_CLIENTE"
     * @return Optional<Rol> — vacío si no existe el rol
     */
    Optional<Rol> findByNombre(String nombre);

    /**
     * Verifica si existe un rol con el nombre dado.
     * Útil para el DataInitializer que crea roles al arrancar.
     *
     * @param nombre nombre del rol a verificar
     * @return true si el rol ya existe en BD
     */
    boolean existsByNombre(String nombre);
}
