/**
 * Capa de Persistencia (Repositorios).
 *
 * Interfaces que extienden JpaRepository<Entidad, TipoId>
 * de Spring Data JPA. Hibernate actúa como proveedor JPA.
 *
 * Spring Data JPA genera automáticamente las implementaciones
 * en tiempo de ejecución. Solo se necesita declarar la interfaz.
 *
 * Capacidades disponibles sin escribir SQL:
 *  - CRUD completo (save, findById, findAll, delete...)
 *  - Paginación y ordenamiento
 *  - Query methods por nombre (findByNombreContaining...)
 *  - @Query con JPQL o SQL nativo
 *
 * Convención de nombres:
 *  - CanchaRepository.java
 *  - ReservaRepository.java
 *  - UsuarioRepository.java
 */
package com.maxsport.reservas.repository;
