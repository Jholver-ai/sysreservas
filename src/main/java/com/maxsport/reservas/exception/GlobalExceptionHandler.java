package com.maxsport.reservas.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;

/**
 * GlobalExceptionHandler
 * ─────────────────────────────────────────────────────────────────────────
 * Centraliza el manejo de excepciones para TODOS los @Controller.
 *
 * @ControllerAdvice → intercepta excepciones lanzadas en cualquier
 * controlador antes de que lleguen al usuario como error 500 genérico.
 *
 * TIPOS DE RESPUESTA:
 *  - Vistas Thymeleaf con mensaje de error (para flujos MVC normales)
 *  - Redirect con flash attributes (para mantener el mensaje tras redirect)
 *
 * JERARQUÍA DE MANEJO (del más específico al más general):
 *  1. ReservaException         → conflictos de negocio (409)
 *  2. RecursoNoEncontradoException → entidad no encontrada (404)
 *  3. BindException            → errores de validación de formularios
 *  4. AccessDeniedException    → sin permisos (403)
 *  5. Exception                → cualquier error no contemplado (500)
 * ─────────────────────────────────────────────────────────────────────────
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ── 1. Errores de negocio de Reserva ────────────────────────────────

    /**
     * Captura ReservaException lanzada en ReservaServiceImpl.
     *
     * En lugar de mostrar una página de error, redirige al formulario
     * con el mensaje de error en un flash attribute.
     * Flash attributes sobreviven al redirect y luego se eliminan.
     */
    @ExceptionHandler(ReservaException.class)
    public String handleReservaException(ReservaException ex,
                                          RedirectAttributes redirectAttributes) {
        log.warn("Error de negocio en reserva [{}]: {}", ex.getCodigoError(), ex.getMessage());

        redirectAttributes.addFlashAttribute("errorMensaje", ex.getMessage());
        redirectAttributes.addFlashAttribute("errorCodigo",  ex.getCodigoError());

        // Redirige al listado de canchas para que el usuario vuelva a intentar
        return "redirect:/reserva/canchas";
    }

    // ── 2. Recurso no encontrado ─────────────────────────────────────────

    /**
     * Captura RecursoNoEncontradoException y muestra la página 404.
     */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public String handleRecursoNoEncontrado(RecursoNoEncontradoException ex,
                                             Model model) {
        log.warn("Recurso no encontrado: {}", ex.getMessage());

        model.addAttribute("mensaje",  ex.getMessage());
        model.addAttribute("recurso",  ex.getRecurso());
        model.addAttribute("idBuscado", ex.getId());

        return "error/404";
    }

    // ── 3. Errores de validación de formularios ──────────────────────────

    /**
     * Captura errores de @Valid / @Validated en formularios MVC.
     * BindException se lanza cuando falla la validación del @ModelAttribute.
     *
     * Construye un mensaje con todos los campos inválidos y sus mensajes,
     * y lo expone al modelo para mostrarlo en la vista.
     */
    @ExceptionHandler(BindException.class)
    public String handleValidacionFormulario(BindException ex,
                                              Model model) {
        log.warn("Error de validación en formulario: {}", ex.getMessage());

        // Concatena todos los mensajes de error de campos individuales
        String mensajesError = ex.getBindingResult()
                .getAllErrors()
                .stream()
                .map(error -> {
                    if (error instanceof FieldError fe) {
                        return String.format("'%s': %s", fe.getField(), fe.getDefaultMessage());
                    }
                    return error.getDefaultMessage();
                })
                .collect(Collectors.joining(" | "));

        model.addAttribute("errorValidacion", mensajesError);

        // Vuelve al formulario de reserva para corregir errores
        return "reserva/nueva";
    }

    // ── 4. Acceso denegado (403) ─────────────────────────────────────────

    /**
     * Captura intentos de acceso a recursos sin los permisos necesarios.
     * Ejemplo: CLIENTE intentando acceder a /admin/**
     *
     * Spring Security lanza AccessDeniedException antes de que llegue
     * al controlador, pero este handler lo captura para una respuesta MVC.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccesoDenegado(AccessDeniedException ex, Model model) {
        log.warn("Acceso denegado: {}", ex.getMessage());
        model.addAttribute("mensaje", "No tienes permisos para acceder a esta página.");
        return "error/403";
    }

    // ── 5. Error genérico (500) ──────────────────────────────────────────

    /**
     * Captura cualquier excepción no contemplada.
     * Muestra una página de error genérica sin exponer detalles técnicos.
     *
     * En producción, estos errores deben monitorearse con herramientas
     * como Sentry, Datadog o simplemente revisando los logs del servidor.
     */
    @ExceptionHandler(Exception.class)
    public String handleErrorGenerico(Exception ex, Model model) {
        log.error("Error inesperado en el sistema: {}", ex.getMessage(), ex);

        model.addAttribute("mensaje",
                "Ocurrió un error inesperado. Por favor, intenta nuevamente.");
        // No se expone ex.getMessage() al usuario en producción
        return "error/500";
    }
}
