package com.uniajc.sistemaprestamos.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PrestamoWebController {

    @GetMapping("/gestion-prestamos")
    public String mostrarGestionPrestamos(HttpSession session) {

        String rolUsuario =
                (String) session.getAttribute("rolUsuario");

        // Solo ADMIN y ENCARGADO pueden gestionar préstamos
        if (rolUsuario == null ||
            (!rolUsuario.equalsIgnoreCase("ADMIN") &&
             !rolUsuario.equalsIgnoreCase("ENCARGADO"))) {

            return "redirect:/";
        }

        return "gestion-prestamos";
    }
}
