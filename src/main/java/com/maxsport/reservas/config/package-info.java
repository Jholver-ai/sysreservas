/**
 * Clases de Configuración de Spring.
 *
 * Contiene las clases @Configuration que definen beans
 * y configuraciones del framework.
 *
 * Archivos previstos:
 *
 *  SecurityConfig.java
 *    → Extiende la cadena de filtros de Spring Security
 *    → Define qué rutas son públicas y cuáles requieren auth
 *    → Configura el formulario de login/logout
 *    → Configura el PasswordEncoder (BCrypt)
 *    → Define roles: ROLE_ADMIN, ROLE_CLIENTE
 *
 *  WebMvcConfig.java (opcional)
 *    → Configuración adicional de Spring MVC
 *    → Interceptores, formatters, CORS si se necesita
 */
package com.maxsport.reservas.config;
