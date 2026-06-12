package com.maxsport.reservas.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;

/**
 * CustomAuthenticationSuccessHandler
 * ─────────────────────────────────────────────────────────────────────────
 * Se ejecuta inmediatamente DESPUÉS de un login exitoso.
 *
 * PROPÓSITO:
 *   Redirigir al usuario a la página correcta según su rol:
 *   - ROLE_ADMIN    → /admin/dashboard (gestión del sistema)
 *   - ROLE_EMPLEADO → /admin/reservas  (gestión de reservas)
 *   - ROLE_CLIENTE  → /reserva/canchas (catálogo para reservar)
 *
 * Si no se define este handler, Spring Security redirige siempre
 * a la misma URL sin distinguir roles, lo que no es útil aquí.
 * ─────────────────────────────────────────────────────────────────────────
 */
@Component
@Slf4j
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private static final String URL_ADMIN    = "/admin/dashboard";
    private static final String URL_EMPLEADO = "/admin/reservas";
    private static final String URL_CLIENTE  = "/reserva/canchas";
    private static final String URL_DEFAULT  = "/";

    /**
     * Se llama automáticamente por Spring Security tras autenticación exitosa.
     *
     * @param request        petición HTTP original
     * @param response       respuesta HTTP para hacer el redirect
     * @param authentication objeto con los datos del usuario autenticado y sus roles
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        String correo = authentication.getName();
        String urlDestino = determinarUrlDestino(authentication.getAuthorities());

        log.info("Login exitoso — usuario: {} → redirigiendo a: {}", correo, urlDestino);

        response.sendRedirect(request.getContextPath() + urlDestino);
    }

    /**
     * Determina la URL de redirección según el rol del usuario.
     *
     * Prioridad de roles si un usuario tiene varios:
     * 1. ADMIN    → dashboard completo
     * 2. EMPLEADO → gestión de reservas
     * 3. CLIENTE  → catálogo de canchas
     *
     * @param authorities colección de roles del usuario autenticado
     * @return URL a la que redirigir
     */
    private String determinarUrlDestino(Collection<? extends GrantedAuthority> authorities) {
        // Verificar en orden de prioridad
        for (GrantedAuthority authority : authorities) {
            if ("ROLE_ADMIN".equals(authority.getAuthority())) {
                return URL_ADMIN;
            }
        }
        for (GrantedAuthority authority : authorities) {
            if ("ROLE_EMPLEADO".equals(authority.getAuthority())) {
                return URL_EMPLEADO;
            }
        }
        for (GrantedAuthority authority : authorities) {
            if ("ROLE_CLIENTE".equals(authority.getAuthority())) {
                return URL_CLIENTE;
            }
        }
        // Fallback para roles no contemplados
        return URL_DEFAULT;
    }
}
