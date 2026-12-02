package com.minipedidos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminPageController {

    // La barra final es importante: los recursos del panel se resuelven
    // contra /admin/ y asi evitamos enlaces rotos.
    @GetMapping("/admin")
    public String panelSinBarraFinal() {
        return "redirect:/admin/";
    }

    @GetMapping("/admin/")
    public String panelAdministracion() {
        return "forward:/admin/index.html";
    }
}
