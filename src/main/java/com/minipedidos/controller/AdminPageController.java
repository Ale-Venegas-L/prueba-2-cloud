package com.minipedidos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminPageController {

    // Un unico panel de administracion, protegido por Spring Security.
    @GetMapping({"/admin", "/admin/"})
    public String panelAdministracion() {
        return "forward:/admin/index.html";
    }

    // La raiz redirige al panel; si no hay sesion, Security manda al login.
    @GetMapping("/")
    public String inicio() {
        return "redirect:/admin/";
    }
}
