/**
 * Data Transfer Objects (DTOs).
 *
 * Objetos planos (POJO) usados para transferir datos entre capas
 * sin exponer directamente las entidades JPA.
 *
 * Ventajas:
 *  - Evita exponer campos sensibles (contraseñas, etc.)
 *  - Permite combinar datos de varias entidades
 *  - Desacopla la API del modelo de base de datos
 *  - Facilita la validación con Jakarta Validation (@NotNull, @Size...)
 *
 * Tipos de DTOs previstos:
 *  - UsuarioRegistroDto.java   → formulario de registro
 *  - ReservaRequestDto.java    → crear/editar reserva
 *  - ReservaResponseDto.java   → datos de reserva para la vista
 *  - CanchaDto.java            → datos de cancha para formularios
 */
package com.maxsport.reservas.dto;
