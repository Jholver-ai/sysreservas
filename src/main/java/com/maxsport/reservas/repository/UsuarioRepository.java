package com.maxsport.reservas.repository;

import com.maxsport.reservas.model.Rol;
import com.maxsport.reservas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio JPA para la entidad Usuario.
 *
 * Hereda de JpaRepository<Usuario, Long>:
 *  - Usuario → tipo de la entidad
 *  - Long    → tipo de la clave primaria (id_usuario)
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca un usuario por correo electrónico.
     * Usado por Spring Security (UserDetailsService) para autenticar.
     *
     * SQL: SELECT * FROM usuarios WHERE correo = ?
     *
     * @param correo correo del usuario
     * @return Optional<Usuario> — vacío si no existe
     */
    Optional<Usuario> findByCorreo(String correo);

    /**
     * Verifica si ya existe un usuario registrado con ese correo.
     * Útil para validar el formulario de registro.
     *
     * @param correo correo a verificar
     * @return true si el correo ya está registrado
     */
    boolean existsByCorreo(String correo);

    /**
     * Lista todos los usuarios activos del sistema.
     *
     * @param activo true para activos, false para inactivos
     * @return lista de usuarios filtrados por estado
     */
    List<Usuario> findByActivoTrue();

    /**
     * Lista todos los usuarios que tienen un rol específico.
     *
     * @param rol rol a filtrar
     * @return lista de usuarios con ese rol
     */
    List<Usuario> findByRol(Rol rol);

    /**
     * Busca usuarios cuyo nombre contiene el texto dado (case-insensitive).
     * Útil para el buscador del panel de administración.
     *
     * SQL: SELECT * FROM usuarios WHERE LOWER(nombre) LIKE LOWER('%texto%')
     *
     * @param nombre texto a buscar en el nombre
     * @return lista de usuarios que coinciden
     */
    List<Usuario> findByNombreContainingIgnoreCase(String nombre);

    /**
     * Consulta JPQL personalizada: carga usuario junto con su rol
     * en una sola consulta (evita N+1 queries).
     *
     * @param correo correo del usuario
     * @return Optional<Usuario> con el rol ya cargado
     */
    @Query("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.correo = :correo")
    Optional<Usuario> findByCorreoWithRol(@Param("correo") String correo);
}
