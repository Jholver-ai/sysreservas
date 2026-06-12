package com.maxsport.reservas.service;

import com.maxsport.reservas.dto.PagoDTO;
import com.maxsport.reservas.model.EstadoPago;

import java.util.List;

/**
 * PagoService — Contrato de la capa de negocio para Pagos.
 * ─────────────────────────────────────────────────────────────────────────
 * OPERACIONES:
 *
 *  CLIENTE:
 *   - iniciarPago()          → crea el pago PENDIENTE y genera el QR
 *   - obtenerQrPago()        → devuelve el QR ya generado de un pago
 *   - obtenerDetallePago()   → datos completos de un pago
 *
 *  ADMINISTRADOR:
 *   - confirmarPago()        → PENDIENTE → PAGADO + confirma la reserva
 *   - rechazarPago()         → PENDIENTE → RECHAZADO
 *   - reembolsarPago()       → PAGADO    → REEMBOLSADO
 *   - listarPagos()          → todos los pagos del sistema
 *   - listarPagosPorEstado() → filtrar por estado
 *   - obtenerQrComoBytes()   → imagen PNG para endpoint de imagen
 * ─────────────────────────────────────────────────────────────────────────
 */
public interface PagoService {

    /**
     * Crea un pago PENDIENTE para una reserva y genera el QR si aplica.
     *
     * Flujo:
     *  1. Valida que la reserva existe y no tiene pago activo
     *  2. Calcula el monto desde la reserva
     *  3. Crea la entidad Pago con estado PENDIENTE
     *  4. Si método = YAPE o PLIN → genera QR con ZXing
     *  5. Retorna PagoDTO con qrBase64 listo para la vista
     *
     * @param dto             datos del formulario (idReserva + metodoPago)
     * @param correoUsuario   correo del usuario autenticado (seguridad)
     * @return PagoDTO con todos los datos + qrBase64 (null si es EFECTIVO)
     */
    PagoDTO iniciarPago(PagoDTO dto, String correoUsuario);

    /**
     * Retorna los datos del pago con el QR regenerado (si aplica).
     * Útil cuando el usuario navega de vuelta a la pantalla de pago.
     *
     * @param idPago         ID del pago
     * @param correoUsuario  correo del usuario autenticado
     * @return PagoDTO con qrBase64 actualizado
     */
    PagoDTO obtenerQrPago(Long idPago, String correoUsuario);

    /**
     * Genera la imagen QR como bytes PNG.
     * Se usa en el endpoint GET /pago/{id}/qr-imagen para servir
     * la imagen directamente con Content-Type: image/png.
     *
     * @param idPago         ID del pago
     * @param correoUsuario  correo del usuario autenticado
     * @return array de bytes de la imagen PNG
     */
    byte[] obtenerQrComoBytes(Long idPago, String correoUsuario);

    /**
     * Retorna el detalle del pago sin regenerar el QR.
     *
     * @param idPago         ID del pago
     * @param correoUsuario  correo del usuario (para validar propiedad)
     * @return PagoDTO con datos del pago
     */
    PagoDTO obtenerDetallePago(Long idPago, String correoUsuario);

    /**
     * Busca el pago asociado a una reserva.
     *
     * @param idReserva     ID de la reserva
     * @param correoUsuario correo del usuario autenticado
     * @return PagoDTO con datos del pago y QR si aplica
     */
    PagoDTO obtenerPagoPorReserva(Long idReserva, String correoUsuario);

    // ── ADMINISTRADOR ─────────────────────────────────────────────────────

    /**
     * Confirma el pago: PENDIENTE → PAGADO.
     * También actualiza la reserva asociada a CONFIRMADA.
     *
     * @param idPago           ID del pago a confirmar
     * @param numeroOperacion  código de operación proporcionado por el cliente
     * @param observaciones    notas del administrador (opcional)
     * @return PagoDTO actualizado
     */
    PagoDTO confirmarPago(Long idPago, String numeroOperacion, String observaciones);

    /**
     * Rechaza el pago: PENDIENTE → RECHAZADO.
     *
     * @param idPago        ID del pago a rechazar
     * @param observaciones motivo del rechazo
     * @return PagoDTO actualizado
     */
    PagoDTO rechazarPago(Long idPago, String observaciones);

    /**
     * Reembolsa un pago: PAGADO → REEMBOLSADO.
     * Se llama cuando la reserva se cancela después de haber sido pagada.
     *
     * @param idPago ID del pago a reembolsar
     * @return PagoDTO actualizado
     */
    PagoDTO reembolsarPago(Long idPago);

    /**
     * Lista todos los pagos del sistema, más recientes primero.
     *
     * @return lista de PagoDTO
     */
    List<PagoDTO> listarTodosPagos();

    /**
     * Lista pagos filtrados por estado.
     *
     * @param estado estado a filtrar
     * @return lista de PagoDTO con ese estado
     */
    List<PagoDTO> listarPagosPorEstado(EstadoPago estado);

    /**
     * Retorna el detalle de cualquier pago (sin restricción de usuario).
     * Solo para administradores.
     *
     * @param idPago ID del pago
     * @return PagoDTO
     */
    PagoDTO obtenerDetallePorAdmin(Long idPago);
}
