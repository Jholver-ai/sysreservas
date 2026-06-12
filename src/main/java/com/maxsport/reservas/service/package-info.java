/**
 * Capa de Negocio (Interfaces de Servicio).
 *
 * Define los contratos (interfaces) de la lógica de negocio.
 * Beneficios de usar interfaces:
 *  - Desacoplamiento entre capas
 *  - Facilita los tests unitarios con mocks
 *  - Permite múltiples implementaciones (ej: mock para tests)
 *
 * Convención de nombres:
 *  - CanchaService.java    (interfaz)
 *  - ReservaService.java   (interfaz)
 *  - UsuarioService.java   (interfaz)
 *
 * Las implementaciones viven en el subpaquete impl/
 */
package com.maxsport.reservas.service;
