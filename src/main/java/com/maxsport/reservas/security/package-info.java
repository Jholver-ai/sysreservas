/**
 * Configuración y componentes de Spring Security.
 *
 * Clases responsables de:
 *  - Autenticación: verificar quién es el usuario
 *  - Autorización:  qué puede hacer el usuario
 *
 * Componentes previstos:
 *
 *  UserDetailsServiceImpl.java
 *    → Implementa UserDetailsService de Spring Security
 *    → Carga el usuario desde la BD por username/email
 *    → Retorna un objeto UserDetails con roles y contraseña
 *
 * La configuración de reglas HTTP (qué URLs proteger,
 * login form, logout) se gestiona en config/SecurityConfig.java
 * para mantener separadas las responsabilidades.
 */
package com.maxsport.reservas.security;
