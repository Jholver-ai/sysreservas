# 🔐 Sistema de Roles y Permisos - MaxSport Reservas

## Roles del Sistema

### 1. 👤 ROLE_CLIENTE (Usuario Final)
**Función:** Reservar canchas y gestionar sus propias reservas

**Acceso:**
- ✅ Catálogo de canchas, horarios disponibles
- ✅ Crear, ver y cancelar reservas propias
- ✅ Realizar pagos y ver códigos QR

**Restricciones:**
- ❌ Panel de administración
- ❌ Ver o gestionar reservas de otros usuarios

**Login redirige a:** `/reserva/canchas`

---

### 2. 👔 ROLE_EMPLEADO (Trabajador/Recepcionista)
**Función:** Gestionar reservas y pagos del día a día

**Acceso:**
- ✅ Ver y gestionar todas las reservas
- ✅ Confirmar/rechazar/cambiar estado de reservas
- ✅ Ver y gestionar todos los pagos
- ✅ Confirmar/rechazar/reembolsar pagos

**Restricciones:**
- ❌ Dashboard administrativo
- ❌ Reportes Excel
- ❌ Gestión de usuarios
- ❌ Hacer reservas como cliente

**Login redirige a:** `/admin/reservas`

---

### 3. 👨‍💼 ROLE_ADMIN (Administrador)
**Función:** Administración completa del sistema

**Acceso:**
- ✅ Todo lo que tiene EMPLEADO
- ✅ Dashboard con estadísticas
- ✅ Reportes Excel (reservas, ingresos, ocupación)
- ✅ Gestión de usuarios (futuro)
- ✅ Configuración del sistema

**Restricciones:**
- ❌ Hacer reservas como cliente

**Login redirige a:** `/admin/dashboard`

---

## Usuarios por Defecto

| Rol | Email | Contraseña |
|-----|-------|-----------|
| ADMIN | `admin@maxsport.com` | `Admin1234!` |
| EMPLEADO | `empleado@maxsport.com` | `Empleado1234!` |

⚠️ **CAMBIAR estas credenciales antes de producción.**

---

## Configuración de Seguridad

### SecurityConfig.java

```java
// Dashboard y reportes: solo ADMIN
.requestMatchers("/admin/dashboard").hasRole("ADMIN")
.requestMatchers("/admin/reportes/**").hasRole("ADMIN")

// Gestión de reservas y pagos: ADMIN y EMPLEADO
.requestMatchers("/admin/reservas/**").hasAnyRole("ADMIN", "EMPLEADO")
.requestMatchers("/admin/pagos/**").hasAnyRole("ADMIN", "EMPLEADO")

// Reservas: solo CLIENTE
.requestMatchers("/reserva/**").hasRole("CLIENTE")
```

### CustomAuthenticationSuccessHandler.java

Redirige automáticamente según el rol tras login exitoso.

---

## Ejemplos de Uso

### Cliente reserva una cancha
1. Login → `/reserva/canchas`
2. Selecciona cancha y horario
3. Confirma reserva → estado PENDIENTE
4. Inicia pago → recibe QR
5. Espera confirmación

### Empleado confirma reserva
1. Login → `/admin/reservas`
2. Ve reservas PENDIENTES
3. Verifica pago en `/admin/pagos`
4. Confirma pago → reserva pasa a CONFIRMADA

### Admin genera reportes
1. Login → `/admin/dashboard`
2. Ve estadísticas generales
3. Va a `/admin/reportes`
4. Descarga Excel de ingresos

---

## Beneficios

✅ **Separación clara de responsabilidades**
- Admin: estrategia y reportes
- Empleado: operación diaria
- Cliente: uso del servicio

✅ **Seguridad mejorada**
- Principio de mínimo privilegio
- Cada rol solo ve lo necesario

✅ **Escalabilidad**
- Fácil agregar nuevos empleados
- Preparado para sub-roles futuros

---

**Versión:** 1.0  
**Última actualización:** Diciembre 2024
