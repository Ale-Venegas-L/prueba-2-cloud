package com.minipedidos.security;

import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

// ==========================================
// 1. CONSTRUCTOR
// ==========================================

public class AdminRecoveryController {

    private final String claveRecuperacion;

    public AdminRecoveryController(
            @Value("${MINIPEDIDOS_RECOVERY_KEY:}") String claveRecuperacion) {

        this.claveRecuperacion = claveRecuperacion;
    }

    // ==========================================
    // 2. MOSTRAR FORMULARIO DE RECUPERACION
    // ==========================================

    @GetMapping("/recovery/admin")
    public String formulario(Model model, HttpServletRequest request) {

        if (!recuperacionHabilitada()) {
            return "redirect:/login?error=recovery_disabled";
        }

        CsrfToken csrf = (CsrfToken) request.getAttribute(
                CsrfToken.class.getName());

        if (csrf == null) {
            return "redirect:/login";
        }

        model.addAttribute("csrfParameterName", csrf.getParameterName());
        model.addAttribute("csrfToken", csrf.getToken());

        return "forward:/recovery-admin.html";
    }

    // ==========================================
    // 3. ACTUALIZAR CONTRASENA
    // ==========================================

    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/recovery/admin")
    public ResponseEntity<String> recuperar(
            @RequestParam String recoveryKey,
            @RequestParam String password,
            @RequestParam String confirmPassword) {

        if (!recuperacionHabilitada()) {
            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("La recuperacion no esta habilitada.");
        }

        if (!claveValida(recoveryKey)) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body("Clave de recuperacion incorrecta.");
        }

        if (password == null
                || password.length() < 12) {

            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("La contrasena debe tener al menos 12 caracteres.");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {

            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("La contrasena no puede superar 72 bytes.");
        }

        if (!password.equals(confirmPassword)) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Las contrasenas no coinciden.");
        }

        // Volver al inicio de sesion
        return ResponseEntity
                .status(HttpStatus.SEE_OTHER)
                .header(org.springframework.http.HttpHeaders.LOCATION, "/login")
                .build();
    }

    // ==========================================
    // 4. COMPROBAR CLAVE TEMPORAL
    // ==========================================

    private boolean recuperacionHabilitada() {
        return claveRecuperacion != null
                && !claveRecuperacion.isBlank();
    }

    private boolean claveValida(String recibida) {

        if (recibida == null) {
            return false;
        }

        return java.security.MessageDigest.isEqual(
                claveRecuperacion.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8),
                recibida.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8));
    }
}