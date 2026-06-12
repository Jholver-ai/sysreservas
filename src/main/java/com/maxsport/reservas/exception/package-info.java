/**
 * Manejo centralizado de excepciones.
 *
 * Clases previstas:
 *
 *  ResourceNotFoundException.java
 *    → Lanzada cuando no se encuentra un recurso (cancha, reserva, usuario)
 *    → Resulta en HTTP 404
 *
 *  ReservaConflictoException.java
 *    → Lanzada cuando hay conflicto de horario en una reserva
 *    → Resulta en HTTP 409 o redirección con mensaje de error
 *
 *  GlobalExceptionHandler.java
 *    → Anotada con @ControllerAdvice
 *    → Captura excepciones lanzadas en cualquier controlador
 *    → Retorna páginas de error Thymeleaf o respuestas JSON
 *    → Centraliza el manejo de errores evitando try-catch repetitivos
 */
package com.maxsport.reservas.exception;
