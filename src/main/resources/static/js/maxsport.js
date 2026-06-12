/**
 * maxsport.js — JavaScript global del sistema MaxSport
 * ─────────────────────────────────────────────────────────────────────
 * Funciones reutilizables por todas las vistas Thymeleaf.
 * No depende de ningún framework externo más allá de Bootstrap 5
 * (ya disponible desde el CDN incluido en el layout).
 */

'use strict';

/* ── Auto-cerrar alertas flash después de 5 s ──────────────── */
(function autoCloseAlerts() {
  document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.alert-auto-close').forEach(el => {
      setTimeout(() => {
        const bsAlert = bootstrap.Alert.getOrCreateInstance(el);
        bsAlert.close();
      }, 5000);
    });
  });
})();

/* ── Activar tooltips de Bootstrap en toda la app ───────────── */
(function initTooltips() {
  document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('[data-bs-toggle="tooltip"]')
      .forEach(el => new bootstrap.Tooltip(el));
  });
})();

/* ── Confirmación antes de borrar/cancelar ──────────────────── */
function confirmarAccion(mensaje) {
  return confirm(mensaje || '¿Estás seguro de esta acción?');
}

/* ── Selector de horario (pantalla nueva reserva) ────────────── */
/**
 * Carga los horarios disponibles de una cancha para una fecha dada.
 * Hace fetch al fragmento Thymeleaf /reserva/horarios?idCancha=X&fecha=Y
 * e inyecta el HTML resultante en #horariosContainer.
 *
 * @param {string} baseUrl  - URL base del endpoint de horarios (inyectada via th:inline)
 */
function cargarHorarios(baseUrl) {
  const idCancha = document.getElementById('idCanchaRequest')?.value;
  const fecha    = document.getElementById('fechaSeleccionada')?.value;
  const container = document.getElementById('horariosContainer');
  const mensaje   = document.getElementById('mensajeHorario');
  const btnReservar = document.getElementById('btnReservar');

  // Limpiar selección previa
  if (document.getElementById('idHorarioRequest'))
    document.getElementById('idHorarioRequest').value = '';
  if (btnReservar) btnReservar.disabled = true;
  ocultarResumen();

  if (!idCancha || !fecha) {
    if (container) container.style.display = 'none';
    if (mensaje) { mensaje.style.display = 'block'; mensaje.textContent = 'Selecciona una cancha y fecha para ver los horarios disponibles.'; }
    return;
  }

  if (mensaje) { mensaje.style.display = 'block'; mensaje.innerHTML = '<span class="text-muted fst-italic">Cargando horarios...</span>'; }
  if (container) container.style.display = 'none';

  fetch(`${baseUrl}?idCancha=${idCancha}&fecha=${fecha}`, {
    headers: { 'X-Requested-With': 'XMLHttpRequest' }
  })
  .then(r => r.text())
  .then(html => {
    const contenido = html.trim();
    if (contenido) {
      container.innerHTML = contenido;
      container.style.display = 'grid';
      if (mensaje) mensaje.style.display = 'none';
    } else {
      if (container) container.style.display = 'none';
      if (mensaje) { mensaje.style.display = 'block'; mensaje.textContent = 'No hay horarios disponibles para esta fecha.'; }
    }
  })
  .catch(() => {
    if (mensaje) { mensaje.style.display = 'block'; mensaje.textContent = 'Error al cargar horarios. Intenta nuevamente.'; }
  });
}

/**
 * Selecciona un bloque horario en la pantalla de nueva reserva.
 * Actualiza el campo oculto idHorarioRequest y el resumen de la reserva.
 */
function seleccionarHorario(btn, idHorario, horaInicio, horaFin, precio) {
  document.querySelectorAll('.horario-btn').forEach(b => b.classList.remove('sel'));
  btn.classList.add('sel');
  document.getElementById('idHorarioRequest').value = idHorario;
  document.getElementById('btnReservar').disabled = false;

  const selectCancha = document.getElementById('idCanchaRequest');
  const nombreCancha = selectCancha.options[selectCancha.selectedIndex].text.split(' — ')[0];
  const fecha = document.getElementById('fechaSeleccionada').value;
  const horas = calcularHoras(horaInicio, horaFin);
  const monto = (precio * horas).toFixed(2);

  const resBox = document.getElementById('resumenBox');
  if (resBox) {
    document.getElementById('resumenCancha').textContent  = nombreCancha;
    document.getElementById('resumenFecha').textContent   = fecha;
    document.getElementById('resumenHorario').textContent = `${horaInicio} – ${horaFin}`;
    document.getElementById('resumenMonto').textContent   = `S/ ${monto}`;
    resBox.style.display = 'block';
  }
}

function calcularHoras(inicio, fin) {
  const [h1, m1] = inicio.split(':').map(Number);
  const [h2, m2] = fin.split(':').map(Number);
  return ((h2 * 60 + m2) - (h1 * 60 + m1)) / 60;
}

function ocultarResumen() {
  const r = document.getElementById('resumenBox');
  if (r) r.style.display = 'none';
}

/* ── Selector de método de pago ─────────────────────────────── */
function seleccionarMetodo(radio) {
  document.querySelectorAll('.metodo-card').forEach(c => c.classList.remove('sel'));
  const card = document.getElementById('card-' + radio.value);
  if (card) card.classList.add('sel');
  const btn = document.getElementById('btnPagar');
  if (btn) btn.disabled = false;
}

/* ── Temporizador QR (15 minutos) ───────────────────────────── */
function iniciarTemporizadorQr(elementId, minutos) {
  const el = document.getElementById(elementId);
  if (!el) return;
  let segundos = (minutos || 15) * 60;

  const intervalo = setInterval(() => {
    if (segundos <= 0) {
      clearInterval(intervalo);
      el.textContent = '00:00';
      el.closest('.timer-badge')?.classList.add('timer-expirado');
      return;
    }
    segundos--;
    const m = String(Math.floor(segundos / 60)).padStart(2, '0');
    const s = String(segundos % 60).padStart(2, '0');
    el.textContent = `${m}:${s}`;
    if (segundos < 180) el.style.color = '#ef4444';
  }, 1000);
}

/* ── Actualizar links de descarga de reportes con fechas ─────── */
function actualizarLinkReporte(anchorId, tipo) {
  const anchor = document.getElementById(anchorId);
  if (!anchor) return;
  const desde = document.getElementById('fechaDesde')?.value || '';
  const hasta  = document.getElementById('fechaHasta')?.value  || '';
  const params = new URLSearchParams();
  if (desde) params.append('desde', desde);
  if (hasta)  params.append('hasta',  hasta);
  let url = `/admin/reportes/${tipo}`;
  if ([...params].length > 0) url += '?' + params.toString();
  anchor.href = url;
}

function limpiarFechasReporte() {
  const d = document.getElementById('fechaDesde');
  const h = document.getElementById('fechaHasta');
  if (d) d.value = '';
  if (h) h.value = '';
  actualizarLinkReporte('linkReservas', 'reservas');
  actualizarLinkReporte('linkIngresos', 'ingresos');
}
