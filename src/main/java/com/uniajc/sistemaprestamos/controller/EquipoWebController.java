package com.uniajc.sistemaprestamos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EquipoWebController {

    @GetMapping("/equipos")
    public String mostrarInventario() {
        return "equipos";
    }

    @GetMapping("/equipos/registrar")
    public String mostrarFormularioRegistro() {
        return "registrar-equipo";
    }
}
