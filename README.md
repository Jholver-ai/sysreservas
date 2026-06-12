# MaxSport — Sistema de Reserva de Canchas Deportivas

Sistema web completo para la gestión y reserva de canchas deportivas. Permite a los clientes reservar canchas de fútbol, tenis, básquet y vóley, pagar mediante Yape, Plin o efectivo, y recibir confirmación inmediata. Los administradores gestionan reservas, pagos y generan reportes en Excel.

> 🎯 **NUEVO:** Sistema de roles mejorado con 3 niveles (ADMIN, EMPLEADO, CLIENTE).  
> 🎨 **NUEVO:** Diseño diferenciado por rol con experiencia única para cada usuario.

---

## 🚀 Inicio Rápido

```bash
# 1. Compilar y ejecutar
mvn spring-boot:run

# 2. Abrir en navegador
http://localhost:8080

# 3. Probar con usuarios por defecto:
# - Admin: admin@maxsport.com / Admin1234!
# - Empleado: empleado@maxsport.com / Empleado1234!
# - Cliente: Registrarse en /registro
```

---

## Tabla de contenidos

- [Tecnologías](#tecnologías)
- [Requisitos previos](#requisitos-previos)
- [Instalación y configuración](#instalación-y-configuración)
- [Credenciales por defecto](#credenciales-por-defecto)
- [Sistema de Roles y Permisos](#sistema-de-roles-y-permisos)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Funcionalidades](#funcionalidades)
- [Pantallas del sistema](#pantallas-del-sistema)
- [API de rutas](#api-de-rutas)
- [Tests](#tests)
- [Variables de configuración](#variables-de-configuración)

---

## Tecnologías

| Capa | Tecnología | Versión |
|---|---|---|
| Backend | Spring Boot | 3.2.5 |
| Lenguaje | Java | 17 |
| Persistencia | Spring Data JPA + Hibernate | incluido en Boot |
| Base de datos | MySQL | 8.0+ |
| Seguridad | Spring Security 6 | incluido en Boot |
| Plantillas | Thymeleaf | incluido en Boot |
| CSS/JS | Bootstrap | 5.3.3 |
| Iconos | Bootstrap Icons | 1.11.3 |
| Excel | Apache POI OOXML | 5.2.5 |
| QR | ZXing (Google) | 3.5.3 |
| Reducción boilerplate | Lombok | incluido en Boot |
| Build | Maven | 3.9+ |
| Tests | JUnit 5 + Mockito | incluido en Boot |

---

## Requisitos previos

Antes de correr el proyecto necesitas tener instalado:

### 1. Java 17

Descarga el JDK desde:
- [Eclipse Temurin (recomendado)](https://adoptium.net/es/temurin/releases/?version=17)
- [Oracle JDK 17](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)

Verifica la instalación:
```bash
java -version
# java version "17.x.x"
```

### 2. Maven 3.9+

Descarga desde [maven.apache.org](https://maven.apache.org/download.cgi) o instala con tu gestor de paquetes.

```bash
mvn -version
# Apache Maven 3.9.x
```

> Si usas IntelliJ IDEA o Eclipse, Maven ya viene integrado y no necesitas instalarlo por separado.

### 3. MySQL 8.0+

Descarga desde [mysql.com](https://dev.mysql.com/downloads/mysql/) o instala con:

```bash
# Windows (con Chocolatey)
choco install mysql

# macOS (con Homebrew)
brew install mysql

# Ubuntu/Debian
sudo apt install mysql-server
```

Verifica que el servicio esté corriendo:
```bash
mysql --version
# mysql  Ver 8.0.x
```

### 4. IDE (opcional pero recomendado)

- [IntelliJ IDEA Community](https://www.jetbrains.com/idea/download/) — tiene soporte nativo para Spring Boot
- [VS Code](https://code.visualstudio.com/) con las extensiones: Extension Pack for Java + Spring Boot Extension Pack

---

## Instalación y configuración

### Paso 1 — Clonar el repositorio

```bash
git clone https://github.com/tu-usuario/maxsport-reservas.git
cd maxsport-reservas
```

### Paso 2 — Crear la base de datos en MySQL

Abre MySQL Workbench, DBeaver o la terminal de MySQL y ejecuta:

```sql
CREATE DATABASE maxsport_reservas
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

> No necesitas crear tablas manualmente. Hibernate las genera automáticamente al arrancar la aplicación gracias a `spring.jpa.hibernate.ddl-auto=update`.

### Paso 3 — Configurar la conexión a la base de datos

Edita el archivo `src/main/resources/application.properties`:

```properties
# Ajusta estos valores según tu entorno
spring.datasource.url=jdbc:mysql://localhost:3306/maxsport_reservas?useSSL=false&serverTimezone=America/Lima&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
spring.datasource.username=root
spring.datasource.password=           # ← escribe tu contraseña de MySQL aquí
```

Si MySQL corre en un puerto distinto al 3306, cámbialo en la URL.

### Paso 4 — Compilar e iniciar la aplicación

```bash
mvn spring-boot:run
```

O si prefieres generar el JAR primero:

```bash
mvn clean package -DskipTests
java -jar target/reservas-1.0.0.jar
```

### Paso 5 — Abrir en el navegador

```
http://localhost:8080
```

Al primer arranque, Spring Boot + Hibernate crean automáticamente todas las tablas y el `DataInitializer` carga:
- Los roles `ROLE_ADMIN`, `ROLE_EMPLEADO` y `ROLE_CLIENTE`
- El usuario administrador por defecto
- El usuario empleado por defecto

---

## Credenciales por defecto

El sistema crea automáticamente 3 usuarios con diferentes roles:

### Administrador
| Campo | Valor |
|---|---|
| Correo | `admin@maxsport.com` |
| Contraseña | `Admin1234!` |
| Rol | `ROLE_ADMIN` |

### Empleado
| Campo | Valor |
|---|---|
| Correo | `empleado@maxsport.com` |
| Contraseña | `Empleado1234!` |
| Rol | `ROLE_EMPLEADO` |

> ⚠️ **IMPORTANTE:** Cambia estas credenciales antes de desplegar en producción. Las contraseñas están hasheadas con BCrypt (12 rondas) en la base de datos.

### Cliente de prueba

Puedes registrar tu propia cuenta desde `/registro` o crear una directamente en MySQL:

```sql
-- Primero obtén el id del rol cliente
SELECT id_rol FROM roles WHERE nombre = 'ROLE_CLIENTE';

-- Luego inserta el usuario (contraseña: Test1234!)
INSERT INTO usuarios (nombre, correo, telefono, password, activo, id_rol)
VALUES (
  'Cliente Demo',
  'cliente@test.com',
  '999888777',
  '$2a$12$pN3B3GfkOK0FhPJZqPjkUeA0fZ5J1b2R.DEMO_HASH_EXAMPLE',
  1,
  (SELECT id_rol FROM roles WHERE nombre = 'ROLE_CLIENTE')
);
```

> La forma más sencilla es usar el formulario de registro en `/registro`.

---

## Sistema de Roles y Permisos

El sistema cuenta con **3 roles diferenciados**:

### 1. ROLE_CLIENTE
- **Propósito:** Usuario final que reserva canchas
- **Acceso:** Catálogo de canchas, crear reservas, ver mis reservas, realizar pagos
- **Redirección al login:** `/reserva/canchas`

### 2. ROLE_EMPLEADO
- **Propósito:** Trabajador/recepcionista que gestiona operaciones diarias
- **Acceso:** Gestionar todas las reservas, confirmar/rechazar pagos
- **NO tiene acceso a:** Dashboard, reportes, gestión de usuarios
- **Redirección al login:** `/admin/reservas`

### 3. ROLE_ADMIN
- **Propósito:** Administrador con acceso completo al sistema
- **Acceso:** Todo lo que tiene EMPLEADO + dashboard, reportes Excel, configuración
- **Redirección al login:** `/admin/dashboard`

Ver código de permisos en `SecurityConfig.java` y `CustomAuthenticationSuccessHandler.java`.

---

## Estructura del proyecto

```
maxsport-reservas/
│
├── src/
│   ├── main/
│   │   ├── java/com/maxsport/reservas/
│   │   │   ├── config/
│   │   │   │   ├── DataInitializer.java       # Carga roles y admin al arrancar
│   │   │   │   └── SecurityConfig.java        # Reglas de seguridad HTTP, login, logout
│   │   │   │
│   │   │   ├── controller/
│   │   │   │   ├── AuthController.java        # GET /, /login, GET/POST /registro
│   │   │   │   ├── ReservaController.java     # /reserva/**, /admin/reservas/**
│   │   │   │   ├── PagoController.java        # /pago/**, /admin/pagos/**
│   │   │   │   └── ReporteController.java     # /admin/reportes/**
│   │   │   │
│   │   │   ├── dto/
│   │   │   │   ├── RegistroDTO.java           # Formulario de registro
│   │   │   │   ├── ReservaDTO.java            # Request/Response de reservas y canchas
│   │   │   │   └── PagoDTO.java               # Request/Response de pagos
│   │   │   │
│   │   │   ├── exception/
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── RecursoNoEncontradoException.java
│   │   │   │   └── ReservaException.java
│   │   │   │
│   │   │   ├── model/
│   │   │   │   ├── Usuario.java
│   │   │   │   ├── Rol.java
│   │   │   │   ├── Cancha.java
│   │   │   │   ├── Horario.java
│   │   │   │   ├── Reserva.java
│   │   │   │   ├── Pago.java
│   │   │   │   ├── Reporte.java
│   │   │   │   ├── EstadoReserva.java         # Enum: PENDIENTE, CONFIRMADA, COMPLETADA, CANCELADA
│   │   │   │   ├── EstadoPago.java            # Enum: PENDIENTE, PAGADO, RECHAZADO, REEMBOLSADO
│   │   │   │   └── MetodoPago.java            # Enum: YAPE, PLIN, EFECTIVO
│   │   │   │
│   │   │   ├── repository/
│   │   │   │   ├── UsuarioRepository.java
│   │   │   │   ├── RolRepository.java
│   │   │   │   ├── CanchaRepository.java
│   │   │   │   ├── HorarioRepository.java
│   │   │   │   ├── ReservaRepository.java
│   │   │   │   ├── PagoRepository.java
│   │   │   │   └── ReporteRepository.java
│   │   │   │
│   │   │   ├── security/
│   │   │   │   ├── CustomUserDetailsService.java   # Carga usuario por correo para Spring Security
│   │   │   │   └── CustomAuthenticationSuccessHandler.java  # Redirige según rol tras login
│   │   │   │
│   │   │   ├── service/
│   │   │   │   ├── ReservaService.java        # Interfaz
│   │   │   │   ├── PagoService.java           # Interfaz
│   │   │   │   ├── ReporteService.java        # Interfaz
│   │   │   │   └── impl/
│   │   │   │       ├── ReservaServiceImpl.java
│   │   │   │       ├── PagoServiceImpl.java
│   │   │   │       └── ReporteServiceImpl.java
│   │   │   │
│   │   │   ├── utils/
│   │   │   │   └── QrGeneratorService.java    # Genera QR PNG con ZXing
│   │   │   │
│   │   │   └── ReservaCanchasApplication.java # Clase principal @SpringBootApplication
│   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       │   ├── css/maxsport.css           # Estilos propios de la marca
│   │       │   └── js/maxsport.js             # JavaScript: horarios AJAX, timer QR, Excel
│   │       └── templates/
│   │           ├── layout/base.html           # Layout base con navbar por rol
│   │           ├── index.html                 # Página de inicio
│   │           ├── auth/
│   │           │   ├── login.html
│   │           │   └── registro.html
│   │           ├── reserva/
│   │           │   ├── canchas.html           # Catálogo de canchas
│   │           │   ├── nueva.html             # Formulario de reserva (paso 1)
│   │           │   ├── detalle.html
│   │           │   ├── mis-reservas.html
│   │           │   ├── confirmacion.html
│   │           │   └── horarios.html          # Fragment AJAX para horarios
│   │           ├── pago/
│   │           │   ├── seleccionar-metodo.html
│   │           │   └── pantalla-pago.html     # QR / pantalla de pago
│   │           ├── admin/
│   │           │   ├── dashboard.html
│   │           │   ├── reservas/lista.html
│   │           │   ├── reservas/detalle.html
│   │           │   ├── pagos/lista.html
│   │           │   ├── pagos/detalle.html
│   │           │   └── reportes/panel.html
│   │           └── error/
│   │               ├── 403.html
│   │               ├── 404.html
│   │               └── 500.html
│   │
│   └── test/java/com/maxsport/reservas/service/
│       ├── ReservaServiceTest.java            # 14 casos: reservar, doble reserva, estados
│       ├── UsuarioServiceTest.java            # 10 casos: registro, login, seguridad roles
│       └── ReporteServiceTest.java            # 11 casos: Excel POI, hojas, celdas
│
├── pom.xml
└── README.md
```

---

## Funcionalidades

### Para el cliente

**Registro y autenticación**
- Crear cuenta con nombre, correo, teléfono y contraseña
- Login con correo y contraseña
- Opción "Mantener sesión iniciada" (remember me, 7 días)
- Redirección automática al área de cliente tras login

**Catálogo de canchas**
- Ver todas las canchas disponibles con tipo de deporte y precio por hora
- Filtrar por tipo de deporte (Fútbol, Tenis, Básquet, Vóley)
- Buscar por nombre

**Reserva de canchas**
- Seleccionar cancha, fecha y horario disponible
- Los horarios se cargan dinámicamente vía AJAX al elegir cancha + fecha
- Resumen en tiempo real del monto a pagar antes de confirmar
- Validación automática de conflictos (anti-overbooking)

**Pago**
- Selección de método: Yape, Plin o Efectivo
- Generación de código QR con los datos de pago
- Temporizador de 15 minutos para completar el pago
- Pantalla de confirmación con todos los detalles

**Mis reservas**
- Historial completo de reservas con estado actual
- Ver detalle de cada reserva
- Cancelar reservas PENDIENTES o CONFIRMADAS
- Acceso directo al pago desde el detalle

### Para el administrador y empleado

**Gestión de reservas** (ADMIN y EMPLEADO)
- Ver todas las reservas del sistema con filtros por estado y fecha
- Confirmar, cancelar y cambiar estado de cualquier reserva
- Validación de transiciones de estado:
  - `PENDIENTE → CONFIRMADA` o `CANCELADA`
  - `CONFIRMADA → COMPLETADA` o `CANCELADA`
  - `COMPLETADA` y `CANCELADA` son estados finales

**Gestión de pagos** (ADMIN y EMPLEADO)
- Ver todos los pagos con filtros por estado y método
- Confirmar pagos pendientes (ingresando número de operación)
- Rechazar pagos con motivo
- Reembolsar pagos ya confirmados
- Ver QR del pago para verificación manual

**Dashboard y Reportes** (solo ADMIN)
- Estadísticas en tiempo real: total de reservas, ingresos, pendientes, canchas activas
- Listado de reservas recientes con acceso rápido
- **Reporte de Reservas**: todas las reservas con cliente, cancha, fecha, horario, estado y monto
- **Reporte de Ingresos**: pagos con método, estado y totales por Yape/Plin/Efectivo. Incluye hoja resumen con porcentajes
- **Reporte de Ocupación**: porcentaje de uso por cancha basado en horas reservadas
- Filtro por rango de fechas para todos los reportes
- Archivos `.xlsx` con formato profesional: cabeceras coloreadas, celdas con estados, filas de totales, columnas auto-ajustadas

### Sistema

**Seguridad**
- Autenticación basada en formulario (Spring Security 6)
- Contraseñas encriptadas con BCrypt (12 rondas)
- CSRF activo en todos los formularios
- Protección por roles: `ROLE_ADMIN`, `ROLE_EMPLEADO` y `ROLE_CLIENTE`
- Redirección personalizada según rol tras login
- Acceso denegado con página 403 personalizada
- Logout por POST (protegido contra CSRF)

**Anti-overbooking**
- Verificación de conflictos por cancha, fecha y rango horario en la capa de servicio y base de datos
- Bloqueo atómico del horario al crear la reserva (transaccional)
- Liberación del horario al cancelar la reserva

**Validación**
- Validación de formularios con Jakarta Bean Validation (`@NotNull`, `@NotBlank`, `@Future`, `@Email`, `@Size`)
- Mensajes de error localizados en español
- Patrón PRG (Post-Redirect-Get) para evitar reenvío de formularios

---

## Pantallas del sistema

| # | Ruta | Descripción | Acceso |
|---|---|---|---|
| 1 | `/` | Inicio con hero, canchas destacadas y CTA | Todos |
| 2 | `/login` | Formulario de login | Anónimo |
| 3 | `/registro` | Formulario de registro de cliente | Anónimo |
| 4 | `/reserva/canchas` | Catálogo de canchas con filtros | Todos |
| 5 | `/reserva/nueva` | Formulario de reserva (cancha + fecha + horario) | Cliente, Admin |
| 6 | `/reserva/{id}` | Detalle de reserva y acceso al pago | Cliente, Admin |
| 7 | `/reserva/mis-reservas` | Historial de reservas del cliente | Cliente |
| 8 | `/pago/reserva/{id}/iniciar` | Selección de método de pago | Cliente, Admin |
| 9 | `/pago/{id}` | Pantalla de pago con QR y temporizador | Cliente, Admin |
| 10 | `/reserva/confirmacion` | Confirmación de reserva exitosa | Cliente, Admin |
| 11 | `/admin/dashboard` | Panel de control con estadísticas | Admin |
| 12 | `/admin/reservas` | Gestión de todas las reservas | Admin |
| 13 | `/admin/pagos` | Gestión de todos los pagos | Admin |
| 14 | `/admin/reportes` | Panel de reportes Excel | Admin |

---

## API de rutas

### Rutas públicas (sin autenticación)

```
GET  /                          → Página de inicio
GET  /login                     → Formulario de login
POST /login                     → Procesa autenticación (Spring Security)
GET  /registro                  → Formulario de registro
POST /registro                  → Crea nueva cuenta
POST /logout                    → Cierra sesión
GET  /reserva/canchas           → Catálogo de canchas
```

### Rutas de cliente (`ROLE_CLIENTE` o `ROLE_ADMIN`)

```
GET  /reserva/horarios          → Horarios disponibles (AJAX, fragment)
GET  /reserva/nueva             → Formulario de reserva
POST /reserva/nueva             → Crea la reserva
GET  /reserva/{id}              → Detalle de reserva
GET  /reserva/mis-reservas      → Historial del cliente
POST /reserva/{id}/cancelar     → Cancela reserva propia

GET  /pago/reserva/{id}/iniciar → Selección de método de pago
POST /pago/iniciar              → Crea el pago y genera QR
GET  /pago/{id}                 → Pantalla QR con temporizador
GET  /pago/{id}/qr-imagen       → Imagen QR en PNG
```

### Rutas de gestión (`ROLE_ADMIN` y `ROLE_EMPLEADO`)

```
GET  /admin/reservas                     → Lista con filtros
GET  /admin/reservas/{id}                → Detalle
POST /admin/reservas/{id}/confirmar      → PENDIENTE → CONFIRMADA
POST /admin/reservas/{id}/estado         → Cambio de estado libre
POST /admin/reservas/{id}/cancelar       → Cancelar reserva

GET  /admin/pagos                        → Lista con filtros
GET  /admin/pagos/{id}                   → Detalle
POST /admin/pagos/{id}/confirmar         → Confirmar pago
POST /admin/pagos/{id}/rechazar          → Rechazar pago
POST /admin/pagos/{id}/reembolsar        → Reembolsar pago
```

### Rutas de administración (solo `ROLE_ADMIN`)

```
GET  /admin/dashboard                    → Panel principal con estadísticas

GET  /admin/reportes                     → Panel de reportes
GET  /admin/reportes/reservas            → Descargar Excel de reservas
GET  /admin/reportes/ingresos            → Descargar Excel de ingresos
GET  /admin/reportes/ocupacion           → Descargar Excel de ocupación
```

Todos los endpoints de Excel aceptan parámetros opcionales de fecha:
```
GET /admin/reportes/reservas?desde=2024-01-01&hasta=2024-01-31
```

---

## Tests

El proyecto incluye tests unitarios con JUnit 5 y Mockito. No requieren base de datos (usan mocks).

```bash
# Ejecutar todos los tests
mvn test

# Ejecutar una clase específica
mvn test -Dtest=ReservaServiceTest

# Ejecutar con reporte de cobertura (si tienes JaCoCo)
mvn verify
```

### Cobertura de casos

| Clase | Casos | Qué prueba |
|---|---|---|
| `ReservaServiceTest` | 14 | Crear reserva, doble reserva, cancelar, confirmar, transiciones de estado |
| `UsuarioServiceTest` | 10 | Registro, login, contraseña BCrypt, seguridad por roles |
| `ReporteServiceTest` | 11 | Generación Excel POI, estructura de hojas, cabeceras, cálculo de montos |

---

## Variables de configuración

Todas en `src/main/resources/application.properties`:

| Propiedad | Valor por defecto | Descripción |
|---|---|---|
| `server.port` | `8080` | Puerto del servidor |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/maxsport_reservas...` | URL de conexión a MySQL |
| `spring.datasource.username` | `root` | Usuario MySQL |
| `spring.datasource.password` | _(vacío)_ | Contraseña MySQL |
| `spring.jpa.hibernate.ddl-auto` | `update` | Gestión del esquema (usar `validate` en producción) |
| `spring.jpa.show-sql` | `true` | Mostrar SQL en consola (desactivar en producción) |
| `spring.thymeleaf.cache` | `false` | Cache de plantillas (activar en producción) |
| `pago.yape.numero` | `999000001` | Número de teléfono Yape del negocio |
| `pago.yape.titular` | `MaxSport Canchas` | Nombre del titular Yape |
| `pago.plin.numero` | `999000002` | Número de teléfono Plin del negocio |
| `pago.plin.titular` | `MaxSport Canchas` | Nombre del titular Plin |

### Configuración recomendada para producción

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.thymeleaf.cache=true
logging.level.root=WARN
logging.level.com.maxsport.reservas=INFO
```

---

## Solución de problemas frecuentes

**Error al conectar a MySQL**
```
Communications link failure
```
Verifica que MySQL esté corriendo y que el puerto, usuario y contraseña en `application.properties` sean correctos.

---

**Tablas no creadas automáticamente**

Confirma que la base de datos `maxsport_reservas` existe y que el usuario tiene permisos de `CREATE TABLE`. Si usas `ddl-auto=update`, Hibernate las crea solo.

---

**Puerto 8080 ocupado**
```
Web server failed to start. Port 8080 was already in use.
```
Cambia el puerto en `application.properties`:
```properties
server.port=8081
```
O detén el proceso que usa el 8080:
```bash
# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F

# Linux/macOS
lsof -i :8080
kill -9 <PID>
```

---

**Lombok no reconocido en el IDE**

En IntelliJ IDEA: `File → Settings → Build, Execution, Deployment → Compiler → Annotation Processors → Enable annotation processing`.

En Eclipse: instala el plugin de Lombok desde [projectlombok.org](https://projectlombok.org/setup/eclipse).

---

## Diagrama de estados de una reserva

```
                    ┌─────────────┐
                    │  PENDIENTE  │ ← Estado inicial al crear reserva
                    └──────┬──────┘
                           │
              ┌────────────┼────────────┐
              ▼                         ▼
      ┌───────────────┐         ┌────────────────┐
      │  CONFIRMADA   │         │   CANCELADA    │ ← Estado final
      └───────┬───────┘         └────────────────┘
              │
    ┌─────────┴──────────┐
    ▼                     ▼
┌────────────────┐  ┌────────────────┐
│  COMPLETADA    │  │   CANCELADA    │
│ (estado final) │  │ (estado final) │
└────────────────┘  └────────────────┘
```

---

## Diagrama de estados de un pago

```
┌─────────────┐
│  PENDIENTE  │ ← Se crea junto con la reserva
└──────┬──────┘
       │
  ┌────┴──────────────────┐
  ▼                        ▼
┌────────┐          ┌────────────┐
│ PAGADO │          │ RECHAZADO  │ ← Estado final
└───┬────┘          └────────────┘
    │
    ▼
┌────────────┐
│ REEMBOLSADO│ ← Estado final
└────────────┘
```

---

## Licencia

Este proyecto fue desarrollado como sistema académico/demostrativo para MaxSport. Libre para uso educativo.
# sysreservas
