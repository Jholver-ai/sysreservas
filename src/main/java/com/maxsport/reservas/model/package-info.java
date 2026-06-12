/**
 * Capa de Modelo (Entidades JPA).
 *
 * Clases anotadas con @Entity que mapean directamente
 * a tablas de la base de datos MySQL mediante Hibernate.
 *
 * Anotaciones JPA que se usarán:
 *  - @Entity          → marca la clase como entidad persistible
 *  - @Table           → especifica el nombre de la tabla
 *  - @Id              → clave primaria
 *  - @GeneratedValue  → estrategia de generación del ID
 *  - @Column          → configuración de columna
 *  - @ManyToOne, @OneToMany, @ManyToMany → relaciones
 *  - @Enumerated      → para campos enum
 *
 * Entidades previstas:
 *  - Usuario.java
 *  - Rol.java
 *  - Cancha.java
 *  - Reserva.java
 *  - HorarioDisponible.java
 */
package com.maxsport.reservas.model;
