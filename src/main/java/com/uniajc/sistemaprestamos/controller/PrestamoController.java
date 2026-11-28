
package com.uniajc.sistemaprestamos.controller;



import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.uniajc.sistemaprestamos.dto.*;
import com.uniajc.sistemaprestamos.service.PrestamoService;

@RestController
@RequestMapping("/api/prestamos")
public class PrestamoController {

    private final PrestamoService prestamoService;

    public PrestamoController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    // =========================================
    // VALIDAR ROL Y USUARIO DE LA SESIÓN
    // =========================================

    private boolean tieneRol(HttpSession session, String... roles) {

        if (session == null) {
            return false;
        }

        String rolUsuario = (String) session.getAttribute("rolUsuario");

        if (rolUsuario == null) {
            return false;
        }

        for (String rol : roles) {
            if (rol.equalsIgnoreCase(rolUsuario)) {
                return true;
            }
        }

        return false;
    }

    private Long obtenerIdResponsable(HttpSession session) {

        if (session == null) {
            return null;
        }

        Object id = session.getAttribute("idUsuario");

        if (id instanceof Number) {
            return ((Number) id).longValue();
        }

        return null;
    }

    // =========================================
    // REGISTRAR ENTREGA
    // =========================================

    @PostMapping("/entregas")
    public ResponseEntity<?> registrarEntrega(
            @Valid @RequestBody RegistrarPrestamoRequest datos,
            HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para registrar entregas.");
        }

        Long idResponsable = obtenerIdResponsable(session);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prestamoService.registrarEntrega(
                        datos, idResponsable));
    }

    // =========================================
    // REGISTRAR DEVOLUCIÓN
    // =========================================

    @PostMapping("/{id}/devoluciones")
    public ResponseEntity<?> registrarDevolucion(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarDevolucionRequest datos,
            HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para registrar devoluciones.");
        }

        Long idResponsable = obtenerIdResponsable(session);

        return ResponseEntity.ok(
                prestamoService.registrarDevolucion(
                        id, datos, idResponsable));
    }

    // =========================================
    // REGISTRAR NOVEDAD
    // =========================================

    @PostMapping("/novedades")
    public ResponseEntity<?> registrarNovedad(
            @Valid @RequestBody RegistrarNovedadRequest datos,
            HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para registrar novedades.");
        }

        Long idResponsable = obtenerIdResponsable(session);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prestamoService.registrarNovedad(
                        datos, idResponsable));
    }

    // =========================================
    // LISTAR PRÉSTAMOS ACTIVOS
    // =========================================

    @GetMapping("/activos")
    public ResponseEntity<?> listarActivos(HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar los préstamos.");
        }

        return ResponseEntity.ok(prestamoService.listarActivos());
    }

    // =========================================
    // LISTAR HISTORIAL
    // =========================================

    @GetMapping("/historial")
    public ResponseEntity<?> listarHistorial(HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar el historial.");
        }

        return ResponseEntity.ok(prestamoService.listarHistorial());
    }

    // =========================================
    // LISTAR PRÉSTAMOS VENCIDOS
    // =========================================

    @GetMapping("/vencidos")
    public ResponseEntity<?> listarVencidos(HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar préstamos vencidos.");
        }

        return ResponseEntity.ok(prestamoService.listarVencidos());
    }

    // =========================================
    // LISTAR PRÉSTAMOS POR USUARIO
    // =========================================

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<?> listarPorUsuario(
            @PathVariable Long idUsuario,
            HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar estos préstamos.");
        }

        return ResponseEntity.ok(
                prestamoService.listarPorUsuario(idUsuario));
    }

    // =========================================
    // LISTAR NOVEDADES
    // =========================================

    @GetMapping("/{id}/novedades")
    public ResponseEntity<?> listarNovedades(
            @PathVariable Long id,
            HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar las novedades.");
        }

        return ResponseEntity.ok(
                prestamoService.listarNovedades(id));
    }

    // =========================================
    // REPORTES
    // =========================================

    @GetMapping("/reportes")
    public ResponseEntity<?> obtenerReporte(HttpSession session) {

        if (!tieneRol(session, "ADMIN", "ENCARGADO")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("No tienes permisos para consultar los reportes.");
        }

        return ResponseEntity.ok(prestamoService.obtenerReporte());
    }

    // =========================================
    // AUDITORÍA: SOLO ADMIN
    // =========================================

    @GetMapping("/auditoria")
    public ResponseEntity<?> listarAuditoria(HttpSession session) {

        if (!tieneRol(session, "ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Solo el administrador puede consultar la auditoría.");
        }

        return ResponseEntity.ok(prestamoService.listarAuditoria());
    }
}

// =========================================
// MANEJO DE ERRORES
// =========================================

@RestControllerAdvice
class PrestamoExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> manejarDatosInvalidos(
            IllegalArgumentException ex) {

        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<String> manejarEstadoInvalido(
            IllegalStateException ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ex.getMessage());
    }
}
