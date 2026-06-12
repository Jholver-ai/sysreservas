package com.maxsport.reservas.controller;

import com.maxsport.reservas.dto.RegistroDTO;
import com.maxsport.reservas.exception.RecursoNoEncontradoException;
import com.maxsport.reservas.model.Rol;
import com.maxsport.reservas.model.Usuario;
import com.maxsport.reservas.repository.RolRepository;
import com.maxsport.reservas.repository.UsuarioRepository;
import com.maxsport.reservas.service.ReservaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * AuthController
 * ─────────────────────────────────────────────────────────────────────────
 *   GET  /           → Página de inicio pública (index.html)
 *   GET  /login      → Formulario de login
 *   GET  /registro   → Formulario de registro
 *   POST /registro   → Procesa el registro del nuevo cliente
 *
 * El POST /login lo maneja Spring Security automáticamente.
 * ─────────────────────────────────────────────────────────────────────────
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final ReservaService    reservaService;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository     rolRepository;
    private final PasswordEncoder   passwordEncoder;

    // ── Página de inicio ─────────────────────────────────────────────────

    /**
     * GET /
     * Página de inicio pública. Muestra hero, canchas destacadas y CTA.
     * Visible tanto para anónimos como para usuarios autenticados.
     */
    @GetMapping("/")
    public String inicio(Model model) {
        try {
            model.addAttribute("canchas", reservaService.listarCanchasDisponibles());
        } catch (Exception e) {
            log.warn("No se pudieron cargar canchas para el índice: {}", e.getMessage());
        }
        return "index";
    }

    // ── Login ────────────────────────────────────────────────────────────

    /**
     * GET /login
     * Si ya está autenticado lo redirige a su área según su rol.
     */
    @GetMapping("/login")
    public String mostrarLogin(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            boolean esAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            return esAdmin ? "redirect:/admin/dashboard" : "redirect:/reserva/mis-reservas";
        }
        return "auth/login";
    }

    // ── Registro ─────────────────────────────────────────────────────────

    /**
     * GET /registro
     * Muestra el formulario de registro. Redirige si ya tiene sesión.
     */
    @GetMapping("/registro")
    public String mostrarRegistro(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            return "redirect:/";
        }
        model.addAttribute("registroDTO", new RegistroDTO());
        return "auth/registro";
    }

    /**
     * POST /registro
     * Crea el nuevo cliente con rol ROLE_CLIENTE y redirige al login.
     * Patrón PRG: siempre redirect tras éxito.
     */
    @PostMapping("/registro")
    public String procesarRegistro(
            @Valid @ModelAttribute("registroDTO") RegistroDTO dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        log.debug("POST /registro — correo: {}", dto.getCorreo());

        // Errores de validación Jakarta
        if (bindingResult.hasErrors()) {
            return "auth/registro";
        }

        // Contraseñas deben coincidir
        if (!dto.getPassword().equals(dto.getConfirmarPassword())) {
            model.addAttribute("error", "Las contraseñas no coinciden.");
            return "auth/registro";
        }

        // Correo único
        if (usuarioRepository.existsByCorreo(dto.getCorreo())) {
            model.addAttribute("error",
                    "El correo " + dto.getCorreo() + " ya está registrado. " +
                    "Intenta iniciar sesión.");
            return "auth/registro";
        }

        // Obtener rol ROLE_CLIENTE
        Rol rolCliente = rolRepository.findByNombre("ROLE_CLIENTE")
                .orElseThrow(() -> new RecursoNoEncontradoException("Rol ROLE_CLIENTE no encontrado"));

        // Crear y guardar usuario
        Usuario nuevo = new Usuario(
                dto.getNombre(),
                dto.getCorreo(),
                dto.getTelefono(),
                passwordEncoder.encode(dto.getPassword()),
                rolCliente
        );
        usuarioRepository.save(nuevo);

        log.info("Usuario registrado: {}", dto.getCorreo());

        redirectAttributes.addFlashAttribute("mensaje",
                "¡Cuenta creada exitosamente! Ya puedes iniciar sesión.");
        return "redirect:/login";
    }
}
