package com.maxsport.reservas.security;

import com.maxsport.reservas.model.Usuario;
import com.maxsport.reservas.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

/**
 * CustomUserDetailsService
 * ─────────────────────────────────────────────────────────────────────────
 * Implementa la interfaz UserDetailsService de Spring Security.
 *
 * RESPONSABILIDAD:
 *   Cuando el usuario intenta hacer login, Spring Security llama a
 *   loadUserByUsername(email). Este método consulta la BD, valida
 *   que la cuenta esté activa y construye el objeto UserDetails
 *   que Spring Security usará internamente para la sesión.
 *
 * FLUJO DE AUTENTICACIÓN:
 *   1. Usuario envía POST /login con correo + contraseña
 *   2. Spring Security intercepta la petición
 *   3. Llama a loadUserByUsername(correo)  ← este servicio
 *   4. Retorna UserDetails con hash de contraseña + roles
 *   5. Spring Security compara la contraseña ingresada con el hash BCrypt
 *   6. Si coincide → sesión autenticada, redirige según rol
 *   7. Si no coincide → redirige a /login?error
 * ─────────────────────────────────────────────────────────────────────────
 */
@Service
@RequiredArgsConstructor   // Lombok: inyecta UsuarioRepository por constructor (mejor práctica)
@Slf4j                     // Lombok: genera logger → log.info(), log.warn(), log.error()
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    /**
     * Carga el usuario desde MySQL por su correo electrónico.
     *
     * El parámetro se llama "username" por contrato de la interfaz,
     * pero en nuestro sistema el username ES el correo.
     *
     * @param correo correo electrónico enviado en el formulario de login
     * @return UserDetails con credenciales y autoridades (roles)
     * @throws UsernameNotFoundException si el correo no existe o la cuenta está inactiva
     */
    @Override
    @Transactional(readOnly = true)   // Solo lectura: optimiza la transacción
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {

        log.debug("Intento de login para correo: {}", correo);

        // 1. Buscar usuario en la BD usando JOIN FETCH (evita N+1 con el rol)
        Usuario usuario = usuarioRepository.findByCorreoWithRol(correo)
                .orElseThrow(() -> {
                    log.warn("Login fallido — correo no encontrado: {}", correo);
                    // Mensaje genérico para no revelar si el correo existe o no (seguridad)
                    return new UsernameNotFoundException(
                            "Credenciales incorrectas");
                });

        // 2. Verificar que la cuenta esté activa
        if (!usuario.getActivo()) {
            log.warn("Login fallido — cuenta inactiva: {}", correo);
            throw new UsernameNotFoundException("La cuenta está desactivada");
        }

        log.debug("Login exitoso para: {} con rol: {}", correo, usuario.getRol().getNombre());

        // 3. Construir la autoridad (rol) que Spring Security entiende
        //    SimpleGrantedAuthority envuelve el String "ROLE_ADMIN" o "ROLE_CLIENTE"
        SimpleGrantedAuthority authority =
                new SimpleGrantedAuthority(usuario.getRol().getNombre());

        // 4. Construir y retornar el objeto UserDetails estándar de Spring Security
        //    User.builder() es el constructor fluido del UserDetails de Spring
        return User.builder()
                .username(usuario.getCorreo())          // username = correo
                .password(usuario.getPassword())        // hash BCrypt almacenado en BD
                .authorities(Collections.singletonList(authority))  // lista de roles
                .accountExpired(false)                  // cuenta no vencida
                .accountLocked(!usuario.getActivo())    // bloqueada si no está activa
                .credentialsExpired(false)              // credenciales no vencidas
                .disabled(!usuario.getActivo())         // deshabilitada si inactiva
                .build();
    }
}
