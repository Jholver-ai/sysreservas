package com.maxsport.reservas.config;

import com.maxsport.reservas.security.CustomAuthenticationSuccessHandler;
import com.maxsport.reservas.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * SecurityConfig
 * ─────────────────────────────────────────────────────────────────────────
 * Clase central de configuración de Spring Security.
 *
 * ANOTACIONES:
 *  @Configuration       → Spring trata esta clase como fuente de beans
 *  @EnableWebSecurity   → activa el soporte completo de Spring Security para MVC
 *  @EnableMethodSecurity → habilita @PreAuthorize / @Secured en métodos de servicio
 *
 * COMPONENTES QUE CONFIGURA:
 *  1. PasswordEncoder    → BCrypt para hashear/verificar contraseñas
 *  2. DaoAuthenticationProvider → conecta UserDetailsService con el encoder
 *  3. SecurityFilterChain → reglas de protección de rutas HTTP
 *  4. AuthenticationManager → expuesto como bean para usarlo en otros servicios
 * ─────────────────────────────────────────────────────────────────────────
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)   // habilita @PreAuthorize en servicios
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService   userDetailsService;
    private final CustomAuthenticationSuccessHandler successHandler;

    // ─────────────────────────────────────────────────────────────────────
    // BEAN 1: PasswordEncoder
    // ─────────────────────────────────────────────────────────────────────

    /**
     * BCryptPasswordEncoder
     *
     * BCrypt aplica una función hash adaptativa con sal (salt) automático.
     * Cada hash generado es diferente aunque la contraseña sea la misma.
     *
     * strength=12 → número de rondas de hashing (2^12 = 4096 iteraciones)
     * Por defecto es 10. A mayor strength, más seguro pero más lento.
     * 12 es un buen balance para producción.
     *
     * USO:
     *   encoder.encode("miPassword")          → genera hash
     *   encoder.matches("miPassword", hash)   → verifica (usado por Spring Security)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // ─────────────────────────────────────────────────────────────────────
    // BEAN 2: DaoAuthenticationProvider
    // ─────────────────────────────────────────────────────────────────────

    /**
     * DaoAuthenticationProvider
     *
     * Conecta los dos componentes clave de la autenticación:
     *  - UserDetailsService → sabe cómo CARGAR el usuario desde la BD
     *  - PasswordEncoder    → sabe cómo VERIFICAR la contraseña
     *
     * Spring Security usa este provider cuando recibe el POST /login.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        // Oculta la excepción interna — siempre muestra "Bad credentials"
        // para no revelar si el usuario existe o la contraseña es incorrecta
        provider.setHideUserNotFoundExceptions(true);
        return provider;
    }

    // ─────────────────────────────────────────────────────────────────────
    // BEAN 3: AuthenticationManager
    // ─────────────────────────────────────────────────────────────────────

    /**
     * AuthenticationManager como bean inyectable.
     *
     * Necesario para poder autenticar programáticamente en el
     * UsuarioService al registrar un nuevo usuario (auto-login tras registro).
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    // ─────────────────────────────────────────────────────────────────────
    // BEAN 4: SecurityFilterChain — reglas de acceso HTTP
    // ─────────────────────────────────────────────────────────────────────

    /**
     * SecurityFilterChain
     *
     * Define TODAS las reglas de seguridad HTTP del sistema:
     *  - Qué rutas son públicas
     *  - Qué rutas requieren autenticación y qué rol
     *  - Cómo se configura el formulario de login
     *  - Cómo funciona el logout
     *  - Protección CSRF
     *
     * IMPORTANTE: el orden de requestMatchers() es significativo.
     * Spring Security evalúa las reglas en el orden declarado.
     * Siempre poner las más específicas primero.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            // ── Proveedor de autenticación ──────────────────────────────
            .authenticationProvider(authenticationProvider())

            // ── Reglas de autorización por URL ──────────────────────────
            .authorizeHttpRequests(auth -> auth

                // Recursos estáticos: CSS, JS, imágenes — siempre públicos
                .requestMatchers(
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/webjars/**"
                ).permitAll()

                // Páginas públicas: inicio, login, registro
                .requestMatchers(
                    "/",
                    "/inicio",
                    "/login",
                    "/registro",
                    "/canchas",          // catálogo público de canchas
                    "/canchas/{id}"      // detalle público de cancha
                ).permitAll()

                // ── RUTAS DE ADMINISTRADOR (gestión del sistema) ──
                // Solo ADMIN: dashboard, reportes, gestión de usuarios
                .requestMatchers("/admin/dashboard").hasRole("ADMIN")
                .requestMatchers("/admin/reportes/**").hasRole("ADMIN")
                .requestMatchers("/admin/usuarios/**").hasRole("ADMIN")

                // ── RUTAS DE GESTIÓN DE RESERVAS ──
                // ADMIN y EMPLEADO: gestión de todas las reservas
                .requestMatchers("/admin/reservas/**").hasAnyRole("ADMIN", "EMPLEADO")

                // ── RUTAS DE GESTIÓN DE PAGOS ──
                // ADMIN y EMPLEADO: gestión de pagos
                .requestMatchers("/admin/pagos/**").hasAnyRole("ADMIN", "EMPLEADO")

                // ── RUTAS DE CLIENTES (reservas propias) ──
                // Solo CLIENTE puede hacer reservas
                .requestMatchers("/reserva/**").hasRole("CLIENTE")

                // Cualquier otra ruta requiere estar autenticado
                .anyRequest().authenticated()
            )

            // ── Formulario de Login ──────────────────────────────────────
            .formLogin(form -> form
                // URL de la página de login (GET → muestra el formulario)
                .loginPage("/login")

                // URL que procesa el POST del formulario (manejado por Spring Security)
                .loginProcessingUrl("/login")

                // Nombre del campo del formulario para el username
                // Debe coincidir con el th:field en el HTML: name="correo"
                .usernameParameter("correo")

                // Nombre del campo del formulario para la contraseña
                // Debe coincidir con: name="password"
                .passwordParameter("password")

                // Handler personalizado: redirige según el rol del usuario
                .successHandler(successHandler)

                // Redirección cuando las credenciales son incorrectas
                // Spring añade ?error a la URL — Thymeleaf lo detecta para mostrar mensaje
                .failureUrl("/login?error=true")

                // La página de login es pública
                .permitAll()
            )

            // ── Logout ──────────────────────────────────────────────────
            .logout(logout -> logout
                // URL que procesa el logout (solo acepta POST por seguridad CSRF)
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "POST"))

                // Página a la que redirige tras cerrar sesión
                .logoutSuccessUrl("/login?logout=true")

                // Invalida la sesión HTTP del servidor
                .invalidateHttpSession(true)

                // Elimina las cookies del navegador
                .deleteCookies("JSESSIONID", "remember-me")

                // Limpia el SecurityContext
                .clearAuthentication(true)

                .permitAll()
            )

            // ── Manejo de excepciones de acceso ─────────────────────────
            .exceptionHandling(ex -> ex
                // Redirige aquí cuando un usuario no autenticado intenta
                // acceder a una ruta protegida
                .authenticationEntryPoint((request, response, authException) ->
                    response.sendRedirect(request.getContextPath() + "/login"))

                // Redirige aquí cuando un usuario autenticado NO tiene permisos
                // para la ruta solicitada (Ej: CLIENTE intenta entrar a /admin)
                .accessDeniedPage("/error/403")
            );
            // ── Protección CSRF ──────────────────────────────────────────
            // CSRF está HABILITADO por defecto en Spring Security (correcto para MVC + Thymeleaf).
            // Thymeleaf inyecta automáticamente el token CSRF en los formularios con th:action.
            // NO desactivar CSRF en aplicaciones con formularios HTML.

        return http.build();
    }
}
