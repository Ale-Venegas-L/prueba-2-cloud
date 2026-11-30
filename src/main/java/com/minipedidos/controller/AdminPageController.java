package com.minipedidos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminPageController {

    // Spring Boot solo resuelve el welcome page en la raiz ("/"), no en
    // subdirectorios. Este reenvio permite abrir el panel en "/admin/".
    @GetMapping({"/admin", "/admin/"})
    public String panelAdministracion() {
        return "forward:/admin/index.html";
    }
}
