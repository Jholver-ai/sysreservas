package com.maxsport.reservas.config;

import com.maxsport.reservas.model.Rol;
import com.maxsport.reservas.model.Usuario;
import com.maxsport.reservas.repository.RolRepository;
import com.maxsport.reservas.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * DataInitializer
 * ─────────────────────────────────────────────────────────────────────────
 * Carga datos esenciales en la base de datos al arrancar la aplicación.
 *
 * Implementa CommandLineRunner: Spring Boot ejecuta el método run()
 * automáticamente después de que el contexto esté completamente cargado.
 *
 * COMPORTAMIENTO IDEMPOTENTE:
 *   Verifica antes de insertar → seguro de ejecutar múltiples veces.
 *   Si los datos ya existen, no los duplica.
 *
 * DATOS QUE INICIALIZA:
 *   1. Roles: ROLE_ADMIN, ROLE_CLIENTE
 *   2. Usuario administrador por defecto (solo si no existe)
 * ─────────────────────────────────────────────────────────────────────────
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RolRepository     rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder   passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("=== Iniciando carga de datos base ===");

        Rol rolAdmin    = crearRolSiNoExiste("ROLE_ADMIN");
        Rol rolEmpleado = crearRolSiNoExiste("ROLE_EMPLEADO");
        Rol rolCliente  = crearRolSiNoExiste("ROLE_CLIENTE");

        crearAdminSiNoExiste(rolAdmin);
        crearEmpleadoSiNoExiste(rolEmpleado);

        log.info("=== Carga de datos base completada ===");
    }

    /**
     * Crea el rol si no existe en la BD.
     *
     * @param nombre nombre del rol ("ROLE_ADMIN" o "ROLE_CLIENTE")
     * @return el rol existente o el recién creado
     */
    private Rol crearRolSiNoExiste(String nombre) {
        return rolRepository.findByNombre(nombre)
                .orElseGet(() -> {
                    Rol nuevoRol = new Rol(nombre);
                    rolRepository.save(nuevoRol);
                    log.info("Rol creado: {}", nombre);
                    return nuevoRol;
                });
    }

    /**
     * Crea el usuario administrador por defecto si no existe.
     * La contraseña se hashea con BCrypt antes de guardar.
     *
     * IMPORTANTE: Cambiar estas credenciales antes de desplegar en producción.
     *
     * @param rolAdmin rol de administrador
     */
    private void crearAdminSiNoExiste(Rol rolAdmin) {
        final String correoAdmin = "admin@maxsport.com";

        if (!usuarioRepository.existsByCorreo(correoAdmin)) {
            Usuario admin = new Usuario(
                    "Administrador MaxSport",
                    correoAdmin,
                    "999000001",
                    passwordEncoder.encode("Admin1234!"),  // hash BCrypt
                    rolAdmin
            );
            usuarioRepository.save(admin);
            log.info("Usuario administrador creado: {} / Admin1234!", correoAdmin);
        } else {
            log.debug("Usuario administrador ya existe, omitiendo creación.");
        }
    }

    /**
     * Crea el usuario empleado por defecto si no existe.
     * Este usuario puede gestionar reservas y pagos.
     *
     * @param rolEmpleado rol de empleado
     */
    private void crearEmpleadoSiNoExiste(Rol rolEmpleado) {
        final String correoEmpleado = "empleado@maxsport.com";

        if (!usuarioRepository.existsByCorreo(correoEmpleado)) {
            Usuario empleado = new Usuario(
                    "Empleado MaxSport",
                    correoEmpleado,
                    "999000002",
                    passwordEncoder.encode("Empleado1234!"),
                    rolEmpleado
            );
            usuarioRepository.save(empleado);
            log.info("Usuario empleado creado: {} / Empleado1234!", correoEmpleado);
        } else {
            log.debug("Usuario empleado ya existe, omitiendo creación.");
        }
    }
}
