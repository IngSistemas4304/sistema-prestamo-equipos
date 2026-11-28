
package com.uniajc.sistemaprestamos.controller;

import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.uniajc.sistemaprestamos.entity.Equipo;
import com.uniajc.sistemaprestamos.entity.Auditoria;
import com.uniajc.sistemaprestamos.service.EquipoService;
import com.uniajc.sistemaprestamos.service.AuditoriaService;

@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final EquipoService equipoService;
    private final AuditoriaService auditoriaService;

    public EquipoController(
            EquipoService equipoService,
            AuditoriaService auditoriaService) {

        this.equipoService = equipoService;
        this.auditoriaService = auditoriaService;
    }

    private Long obtenerIdUsuario(HttpSession session) {
        Integer idUsuario = (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {
            return null;
        }

        return idUsuario.longValue();
    }

    @GetMapping
    public ResponseEntity<List<Equipo>> listarEquipos() {
        return ResponseEntity.ok(equipoService.listarEquipos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Equipo> buscarEquipo(@PathVariable Long id) {
        Equipo equipo = equipoService.buscarEquipo(id);

        if (equipo == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(equipo);
    }

    @PostMapping
    public ResponseEntity<?> registrarEquipo(
            @RequestBody Equipo equipo,
            HttpSession session) {

        String error = equipoService.validarDatos(equipo);

        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        if (equipoService.existeCodigo(equipo.getCodigo())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Ya existe un equipo registrado con ese codigo.");
        }

        Equipo nuevo = equipoService.guardarEquipo(equipo);

        auditoriaService.registrarAccion(
                obtenerIdUsuario(session),
                "REGISTRO_EQUIPO",
                "Se registro el equipo " + nuevo.getCodigo()
                        + " - " + nuevo.getNombre()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizarEquipo(
            @PathVariable Long id,
            @RequestBody Equipo equipo,
            HttpSession session) {

        Equipo existente = equipoService.buscarEquipo(id);

        if (existente == null) {
            return ResponseEntity.notFound().build();
        }

        String error = equipoService.validarDatos(equipo);

        if (error != null) {
            return ResponseEntity.badRequest().body(error);
        }

        if (equipoService.existeCodigoEnOtroEquipo(equipo.getCodigo(), id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Ya existe otro equipo registrado con ese codigo.");
        }

        String estadoAnterior = existente.getEstado();

        equipo.setIdEquipo(id);

        Equipo actualizado = equipoService.guardarEquipo(equipo);

        auditoriaService.registrarAccion(
                obtenerIdUsuario(session),
                "EDICION_EQUIPO",
                "Se edito el equipo " + actualizado.getCodigo()
                        + ". Estado anterior: " + estadoAnterior
                        + ". Estado actual: " + actualizado.getEstado()
        );

        return ResponseEntity.ok(actualizado);
    }

    @GetMapping("/categoria/{idCategoria}")
    public ResponseEntity<List<Equipo>> filtrarPorCategoria(
            @PathVariable Long idCategoria) {

        return ResponseEntity.ok(
                equipoService.filtrarPorCategoria(idCategoria));
    }

    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<Equipo>> filtrarPorEstado(
            @PathVariable String estado) {

        return ResponseEntity.ok(
                equipoService.filtrarPorEstado(estado));
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<Equipo>> buscarPorTexto(
            @RequestParam String texto) {

        if (texto == null || texto.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(
                equipoService.buscarPorTexto(texto.trim()));
    }

    @PatchMapping("/{id}/inactivar")
    public ResponseEntity<?> inactivarEquipo(
            @PathVariable Long id,
            HttpSession session) {

        try {
            Equipo equipoAnterior = equipoService.buscarEquipo(id);

            if (equipoAnterior == null) {
                return ResponseEntity.notFound().build();
            }

            String estadoAnterior = equipoAnterior.getEstado();

            Equipo equipo = equipoService.inactivarEquipo(id);

            auditoriaService.registrarAccion(
                    obtenerIdUsuario(session),
                    "INACTIVACION_EQUIPO",
                    "Se inactivo el equipo " + equipo.getCodigo()
                            + ". Estado anterior: " + estadoAnterior
                            + ". Estado actual: " + equipo.getEstado()
            );

            return ResponseEntity.ok(equipo);

        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ex.getMessage());
        }
    }

    @GetMapping("/{id}/puede-prestarse")
    public ResponseEntity<Boolean> puedePrestarse(@PathVariable Long id) {

        if (equipoService.buscarEquipo(id) == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(equipoService.puedePrestarse(id));
    }

    @GetMapping("/auditoria")
    public ResponseEntity<List<Auditoria>> listarAuditorias() {
        return ResponseEntity.ok(auditoriaService.listarAuditorias());
    }
}
