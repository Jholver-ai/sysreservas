package com.maxsport.reservas.utils;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;

/**
 * QrGeneratorService
 * ─────────────────────────────────────────────────────────────────────────
 * Componente de utilidad que encapsula toda la lógica de generación de QR
 * usando la librería ZXing (Google Zebra Crossing).
 *
 * PROCESO INTERNO:
 *   1. Construir el texto del QR (número + monto + código reserva)
 *   2. Codificar el texto en una BitMatrix (matriz de puntos)
 *   3. Convertir la BitMatrix a imagen PNG en memoria (ByteArrayOutputStream)
 *   4. Codificar el PNG en Base64 para incrustar en HTML
 *
 * OUTPUT:
 *   String Base64 → se usa directamente en el atributo src de <img>:
 *   <img src="data:image/png;base64,{resultado}">
 * ─────────────────────────────────────────────────────────────────────────
 */
@Component
@Slf4j
public class QrGeneratorService {

    /** Tamaño del QR en píxeles (ancho y alto son iguales) */
    private static final int QR_SIZE = 300;

    /** Formato de imagen de salida */
    private static final String QR_FORMAT = "PNG";

    /** Color de los módulos oscuros del QR (negro puro) */
    private static final int COLOR_OSCURO = 0xFF000000;

    /** Color del fondo del QR (blanco puro) */
    private static final int COLOR_FONDO  = 0xFFFFFFFF;

    /**
     * Genera el QR para pago por YAPE.
     *
     * El texto codificado sigue el formato estándar de transferencia:
     *   YAPE|{numero}|{monto}|{codigoReserva}
     *
     * Este formato es legible por aplicaciones de procesamiento de pagos.
     * El usuario de Yape escaneará este QR con su app para ver los datos.
     *
     * @param numeroYape    número de teléfono Yape destino (ej: "999123456")
     * @param monto         monto a pagar
     * @param codigoReserva código único de la reserva (ej: "RES-42")
     * @return imagen PNG del QR codificada en Base64
     */
    public String generarQrYape(String numeroYape, BigDecimal monto, String codigoReserva) {
        String contenido = String.format("YAPE|%s|%.2f|%s",
                numeroYape, monto, codigoReserva);

        log.debug("Generando QR YAPE — número: {}, monto: {}, reserva: {}",
                numeroYape, monto, codigoReserva);

        return generarQrBase64(contenido);
    }

    /**
     * Genera el QR para pago por PLIN.
     *
     * @param numeroPlin    número de teléfono Plin destino
     * @param monto         monto a pagar
     * @param codigoReserva código único de la reserva
     * @return imagen PNG del QR codificada en Base64
     */
    public String generarQrPlin(String numeroPlin, BigDecimal monto, String codigoReserva) {
        String contenido = String.format("PLIN|%s|%.2f|%s",
                numeroPlin, monto, codigoReserva);

        log.debug("Generando QR PLIN — número: {}, monto: {}, reserva: {}",
                numeroPlin, monto, codigoReserva);

        return generarQrBase64(contenido);
    }

    /**
     * Genera un QR genérico con texto libre.
     * Útil para casos de uso personalizados o pruebas.
     *
     * @param texto contenido a codificar en el QR
     * @return imagen PNG del QR codificada en Base64
     */
    public String generarQrTexto(String texto) {
        return generarQrBase64(texto);
    }

    /**
     * Genera la imagen QR como array de bytes PNG (sin codificar en Base64).
     * Útil para responder directamente desde un endpoint con MediaType.IMAGE_PNG.
     *
     * GET /pago/{id}/qr → devuelve la imagen directamente al navegador.
     *
     * @param contenido texto a codificar
     * @return bytes de la imagen PNG
     */
    public byte[] generarQrBytes(String contenido) {
        try {
            BitMatrix matrix = crearBitMatrix(contenido);

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                MatrixToImageConfig config = new MatrixToImageConfig(COLOR_OSCURO, COLOR_FONDO);
                MatrixToImageWriter.writeToStream(matrix, QR_FORMAT, baos, config);
                return baos.toByteArray();
            }
        } catch (WriterException | IOException e) {
            log.error("Error generando QR como bytes para contenido: {}", contenido, e);
            throw new RuntimeException("Error al generar el código QR: " + e.getMessage(), e);
        }
    }

    // ────────────────────────────────────────────────────────────────────
    // MÉTODOS PRIVADOS
    // ────────────────────────────────────────────────────────────────────

    /**
     * Motor principal: convierte texto en una imagen PNG codificada en Base64.
     *
     * Pasos ZXing:
     *  1. QRCodeWriter.encode() → BitMatrix (matriz de bits negros/blancos)
     *  2. MatrixToImageWriter → renderiza la BitMatrix como BufferedImage
     *  3. ByteArrayOutputStream → imagen PNG en memoria
     *  4. Base64.encodeToString() → string para incrustar en HTML
     *
     * @param contenido texto a codificar en el QR
     * @return String Base64 de la imagen PNG
     */
    private String generarQrBase64(String contenido) {
        try {
            BitMatrix matrix = crearBitMatrix(contenido);

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                // MatrixToImageConfig permite personalizar los colores del QR
                MatrixToImageConfig config = new MatrixToImageConfig(COLOR_OSCURO, COLOR_FONDO);
                MatrixToImageWriter.writeToStream(matrix, QR_FORMAT, baos, config);
                byte[] pngBytes = baos.toByteArray();
                return Base64.getEncoder().encodeToString(pngBytes);
            }

        } catch (WriterException | IOException e) {
            log.error("Error generando QR Base64 para contenido: {}", contenido, e);
            throw new RuntimeException("Error al generar el código QR: " + e.getMessage(), e);
        }
    }

    /**
     * Crea la BitMatrix con la configuración de calidad apropiada.
     *
     * HINTS de ZXing:
     *  CHARACTER_SET → UTF-8 para soportar caracteres especiales (acentos, S/)
     *  ERROR_CORRECTION → LEVEL_M (15% de recuperación ante daños)
     *     L=7%, M=15%, Q=25%, H=30% — M es el balance estándar
     *  MARGIN → margen en módulos alrededor del QR (4 es el estándar ISO)
     */
    private BitMatrix crearBitMatrix(String contenido) throws WriterException {
        QRCodeWriter writer = new QRCodeWriter();

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET,      "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION,   ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN,             4);

        return writer.encode(contenido, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, hints);
    }
}
