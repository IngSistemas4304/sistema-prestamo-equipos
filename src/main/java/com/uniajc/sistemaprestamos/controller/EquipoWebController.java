package com.uniajc.sistemaprestamos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/equipos")
@Controller
public class EquipoWebController {

    @GetMapping
    public String mostrarInventario() {
        return "equipos";
    }

    @GetMapping("/registrar")
    public String mostrarFormularioRegistro() {
        return "registrar-equipo";
    }
}
