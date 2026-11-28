package com.uniajc.sistemaprestamos.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniajc.sistemaprestamos.service.DecisionSolicitudService;

@Controller
public class DecisionSolicitudController {

    private final DecisionSolicitudService decisionService;

    public DecisionSolicitudController(
            DecisionSolicitudService decisionService) {

        this.decisionService = decisionService;
    }

    @PostMapping("/decisiones/{idSolicitud}")
    public String registrarDecision(
            @PathVariable Long idSolicitud,
            @RequestParam String decision,
            @RequestParam(required = false) String observacion,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Obtener el rol de la sesión
        String rolUsuario =
                (String) session.getAttribute("rolUsuario");

        // Verificar permisos
        if (rolUsuario == null ||
            (!rolUsuario.equalsIgnoreCase("ADMIN") &&
             !rolUsuario.equalsIgnoreCase("ENCARGADO"))) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No tienes permisos para aprobar o rechazar solicitudes");

            return "redirect:/";
        }

        // Validar ID de solicitud
        if (idSolicitud == null) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La solicitud indicada no es válida");

            return "redirect:/solicitudes/pendientes/vista";
        }

        // Validar decisión
        if (decision == null ||
            (!decision.equalsIgnoreCase("APROBADA") &&
             !decision.equalsIgnoreCase("RECHAZADA"))) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "La decisión debe ser APROBADA o RECHAZADA");

            return "redirect:/solicitudes/pendientes/vista";
        }

        try {

            Integer idResponsable =
                    (Integer) session.getAttribute("idUsuario");

            if (idResponsable == null) {
                return "redirect:/login";
            }

            decisionService.registrarDecision(
                    idSolicitud,
                    idResponsable,
                    decision.toUpperCase(),
                    observacion
            );

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Decisión registrada correctamente"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/solicitudes/pendientes/vista";
    }
}
