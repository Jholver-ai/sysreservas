-- ============================================================
--  MaxSport - Sistema de Reserva de Canchas Deportivas
--  Script de creación de base de datos
--  Motor: MySQL 8.x
--  Encoding: utf8mb4 (soporta emojis y caracteres especiales)
-- ============================================================

-- ── 1. Crear y seleccionar la base de datos ─────────────────
CREATE DATABASE IF NOT EXISTS maxsport_reservas
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE maxsport_reservas;

-- ── 2. roles ────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS roles (
    id_rol  BIGINT       NOT NULL AUTO_INCREMENT,
    nombre  VARCHAR(50)  NOT NULL,
    PRIMARY KEY (id_rol),
    UNIQUE KEY uq_roles_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 3. usuarios ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario  BIGINT        NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(100)  NOT NULL,
    correo      VARCHAR(150)  NOT NULL,
    telefono    VARCHAR(20)            DEFAULT NULL,
    password    VARCHAR(255)  NOT NULL,
    activo      TINYINT(1)    NOT NULL DEFAULT 1,
    id_rol      BIGINT        NOT NULL,
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uq_usuarios_correo (correo),
    CONSTRAINT fk_usuarios_rol FOREIGN KEY (id_rol)
        REFERENCES roles (id_rol)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 4. canchas ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS canchas (
    id_cancha   BIGINT          NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(100)    NOT NULL,
    tipo        VARCHAR(50)     NOT NULL,
    precio_hora DECIMAL(10,2)   NOT NULL,
    activo      TINYINT(1)      NOT NULL DEFAULT 1,
    PRIMARY KEY (id_cancha)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 5. horarios ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS horarios (
    id_horario  BIGINT      NOT NULL AUTO_INCREMENT,
    fecha       DATE        NOT NULL,
    hora_inicio TIME        NOT NULL,
    hora_fin    TIME        NOT NULL,
    disponible  TINYINT(1)  NOT NULL DEFAULT 1,
    id_cancha   BIGINT      NOT NULL,
    PRIMARY KEY (id_horario),
    INDEX idx_horario_cancha_fecha (id_cancha, fecha),
    CONSTRAINT fk_horarios_cancha FOREIGN KEY (id_cancha)
        REFERENCES canchas (id_cancha)
        ON UPDATE CASCADE
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 6. reservas ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS reservas (
    id_reserva   BIGINT      NOT NULL AUTO_INCREMENT,
    fecha_inicio DATETIME    NOT NULL,
    fecha_fin    DATETIME    NOT NULL,
    estado       VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    id_usuario   BIGINT      NOT NULL,
    id_cancha    BIGINT      NOT NULL,
    PRIMARY KEY (id_reserva),
    INDEX idx_reserva_usuario (id_usuario),
    INDEX idx_reserva_cancha  (id_cancha),
    INDEX idx_reserva_estado  (estado),
    CONSTRAINT fk_reservas_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_reservas_cancha FOREIGN KEY (id_cancha)
        REFERENCES canchas (id_cancha)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 7. pagos ────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS pagos (
    id_pago          BIGINT        NOT NULL AUTO_INCREMENT,
    monto            DECIMAL(10,2) NOT NULL,
    metodo_pago      VARCHAR(20)   NOT NULL,
    estado_pago      VARCHAR(20)   NOT NULL DEFAULT 'PENDIENTE',
    fecha_pago       DATETIME               DEFAULT NULL,
    numero_operacion VARCHAR(80)            DEFAULT NULL,
    observaciones    VARCHAR(255)           DEFAULT NULL,
    id_reserva       BIGINT        NOT NULL,
    PRIMARY KEY (id_pago),
    UNIQUE KEY uq_pagos_reserva (id_reserva),
    CONSTRAINT fk_pagos_reserva FOREIGN KEY (id_reserva)
        REFERENCES reservas (id_reserva)
        ON UPDATE CASCADE
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── 8. reportes ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS reportes (
    id_reporte   BIGINT      NOT NULL AUTO_INCREMENT,
    fecha        DATETIME    NOT NULL,
    tipo         VARCHAR(80) NOT NULL,
    formato      VARCHAR(20) NOT NULL,
    contenido    TEXT                 DEFAULT NULL,
    id_usuario   BIGINT               DEFAULT NULL,
    PRIMARY KEY (id_reporte),
    CONSTRAINT fk_reportes_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuarios (id_usuario)
        ON UPDATE CASCADE
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
--  DATOS INICIALES DE REFERENCIA
--  (El DataInitializer de Spring crea roles y admin al arrancar,
--   pero se incluyen aquí como respaldo para carga manual)
-- ============================================================

-- Roles (3 roles: ADMIN, EMPLEADO, CLIENTE)
INSERT IGNORE INTO roles (nombre) VALUES 
    ('ROLE_ADMIN'), 
    ('ROLE_EMPLEADO'), 
    ('ROLE_CLIENTE');

-- Canchas de ejemplo
INSERT IGNORE INTO canchas (id_cancha, nombre, tipo, precio_hora, activo) VALUES
(1, 'Cancha Fútbol 11 - A',  'FUTBOL',     80.00, 1),
(2, 'Cancha Fútbol 11 - B',  'FUTBOL',     80.00, 1),
(3, 'Cancha Fútbol 7  - C',  'FUTBOL',     60.00, 1),
(4, 'Cancha Tenis - 1',      'TENIS',      50.00, 1),
(5, 'Cancha Básquet - 1',    'BASQUET',    45.00, 1),
(6, 'Cancha Vóley - 1',      'VOLLEYBALL', 40.00, 1);

-- ============================================================
--  FIN DEL SCRIPT
-- ============================================================
