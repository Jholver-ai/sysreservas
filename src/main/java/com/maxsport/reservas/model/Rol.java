package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/**
 * Entidad Rol — tabla: roles
 *
 * Representa los perfiles de acceso del sistema.
 * Valores esperados: ROLE_ADMIN, ROLE_EMPLEADO, ROLE_CLIENTE
 *
 * ROLE_ADMIN    → Administrador: gestiona todo el sistema, reportes, usuarios
 * ROLE_EMPLEADO → Trabajador/Recepcionista: gestiona reservas y pagos
 * ROLE_CLIENTE  → Usuario final: realiza reservas
 *
 * Relación:
 *   Rol  1 ──── N  Usuario   (@OneToMany mappedBy="rol")
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Long idRol;

    /**
     * Nombre del rol. Ej: "ROLE_ADMIN", "ROLE_EMPLEADO", "ROLE_CLIENTE"
     * Unique=true evita duplicados en la tabla.
     */
    @Column(name = "nombre", nullable = false, unique = true, length = 50)
    private String nombre;

    /**
     * Relación inversa: un Rol puede tener muchos Usuarios.
     * mappedBy="rol" indica que Usuario es el dueño de la FK.
     * FetchType.LAZY evita cargar todos los usuarios al consultar un rol.
     */
    @OneToMany(mappedBy = "rol", fetch = FetchType.LAZY)
    private Set<Usuario> usuarios = new HashSet<>();

    // Constructor de conveniencia para crear roles por nombre
    public Rol(String nombre) {
        this.nombre = nombre;
    }
}
