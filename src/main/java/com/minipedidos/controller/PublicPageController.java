package com.minipedidos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pagina publica de pedidos. La raiz se sirve desde
 * {@code static/index.html}; /pedidos es un alias amigable.
 */
@Controller
public class PublicPageController {

    @GetMapping({"/pedidos", "/pedidos/"})
    public String pedidos() {
        return "forward:/index.html";
    }

    @GetMapping("/login")
    public String login() {
        return "forward:/login.html";
    }
}
