package com.maxsport.reservas.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Entidad Usuario — tabla: usuarios
 *
 * Representa a los usuarios del sistema (clientes y administradores).
 *
 * Relaciones:
 *   Usuario  N ──── 1  Rol       (@ManyToOne → FK id_rol)
 *   Usuario  1 ──── N  Reserva   (@OneToMany mappedBy="usuario")
 */
@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long idUsuario;

    /** Nombre completo del usuario */
    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    /** Correo electrónico — usado como username para login */
    @Column(name = "correo", nullable = false, unique = true, length = 150)
    private String correo;

    /** Teléfono de contacto */
    @Column(name = "telefono", length = 20)
    private String telefono;

    /**
     * Contraseña almacenada como hash BCrypt.
     * Nunca se guarda en texto plano.
     * length=255 para acomodar el hash de BCrypt (~60 caracteres).
     */
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    /**
     * Indica si la cuenta está activa (true) o fue dada de baja (false).
     * columnDefinition asegura que el valor por defecto en BD sea true.
     */
    @Column(name = "activo", nullable = false, columnDefinition = "TINYINT(1) DEFAULT 1")
    private Boolean activo = true;

    /**
     * FK hacia la tabla roles.
     * @ManyToOne: muchos usuarios pueden tener el mismo rol.
     * EAGER: se carga el rol junto con el usuario (necesario para Spring Security).
     * @JoinColumn: nombre de la columna FK en la tabla usuarios.
     */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_rol", nullable = false)
    private Rol rol;

    /**
     * Un usuario puede tener muchas reservas.
     * cascade = ALL: si se elimina el usuario, se eliminan sus reservas.
     * orphanRemoval: elimina reservas huérfanas automáticamente.
     */
    @OneToMany(mappedBy = "usuario",
               cascade = CascadeType.ALL,
               orphanRemoval = true,
               fetch = FetchType.LAZY)
    private List<Reserva> reservas = new ArrayList<>();

    // Constructor de conveniencia
    public Usuario(String nombre, String correo, String telefono, String password, Rol rol) {
        this.nombre   = nombre;
        this.correo   = correo;
        this.telefono = telefono;
        this.password = password;
        this.rol      = rol;
        this.activo   = true;
    }
}
