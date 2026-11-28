package com.uniajc.sistemaprestamos.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniajc.sistemaprestamos.dto.*;
import com.uniajc.sistemaprestamos.entity.*;
import com.uniajc.sistemaprestamos.repository.*;

@Service
public class PrestamoService {

    private final PrestamoRepository prestamoRepository;
    private final SolicitudRepository solicitudRepository;
    private final EquipoRepository equipoRepository;
    private final NovedadRepository novedadRepository;
    private final AuditoriaRepository auditoriaRepository;

    public PrestamoService(
            PrestamoRepository prestamoRepository,
            SolicitudRepository solicitudRepository,
            EquipoRepository equipoRepository,
            NovedadRepository novedadRepository,
            AuditoriaRepository auditoriaRepository) {

        this.prestamoRepository = prestamoRepository;
        this.solicitudRepository = solicitudRepository;
        this.equipoRepository = equipoRepository;
        this.novedadRepository = novedadRepository;
        this.auditoriaRepository = auditoriaRepository;
    }

    // =========================================
    // REGISTRAR ENTREGA
    // =========================================

    @Transactional
    public Prestamo registrarEntrega(
            RegistrarPrestamoRequest datos,
            Long idResponsable) {

        validarResponsable(idResponsable);

        if (datos == null
                || datos.idSolicitud() == null
                || datos.idEquipo() == null
                || datos.fechaEntrega() == null
                || datos.fechaDevolucionPrevista() == null) {

            throw new IllegalArgumentException(
                    "Todos los datos obligatorios de la entrega deben estar completos.");
        }

        if (datos.idSolicitud() <= 0 || datos.idEquipo() <= 0) {
            throw new IllegalArgumentException(
                    "Los identificadores deben ser positivos.");
        }

        if (datos.fechaDevolucionPrevista()
                .isBefore(datos.fechaEntrega())) {

            throw new IllegalArgumentException(
                    "La fecha de devolución no puede ser anterior a la entrega.");
        }

        Solicitud solicitud = solicitudRepository
                .findById(datos.idSolicitud())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La solicitud indicada no existe."));

        if (!"APROBADA".equalsIgnoreCase(solicitud.getEstado())) {
            throw new IllegalStateException(
                    "No se puede registrar el préstamo porque la solicitud no está aprobada.");
        }

        if (!Objects.equals(solicitud.getIdEquipo(), datos.idEquipo())) {
            throw new IllegalArgumentException(
                    "El equipo seleccionado no corresponde a la solicitud aprobada.");
        }

        if (solicitud.getIdUsuario() == null) {
            throw new IllegalStateException(
                    "La solicitud no tiene un usuario asociado.");
        }

        if (solicitud.getFechaInicio() == null
                || solicitud.getFechaFin() == null) {
            throw new IllegalStateException(
                    "La solicitud no tiene un periodo de fechas válido.");
        }

        if (datos.fechaEntrega().isBefore(solicitud.getFechaInicio())
                || datos.fechaEntrega().isAfter(solicitud.getFechaFin())) {
            throw new IllegalArgumentException(
                    "La fecha de entrega debe estar dentro del periodo aprobado.");
        }

        if (!solicitud.getFechaFin()
                .equals(datos.fechaDevolucionPrevista())) {
            throw new IllegalArgumentException(
                    "La fecha de devolución debe coincidir con la fecha aprobada.");
        }

        if (prestamoRepository.existsByIdSolicitud(datos.idSolicitud())) {
            throw new IllegalStateException(
                    "Esta solicitud ya tiene un préstamo registrado.");
        }

        Equipo equipo = equipoRepository.findById(datos.idEquipo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El equipo indicado no existe."));

        if (!"DISPONIBLE".equalsIgnoreCase(equipo.getEstado())) {
            throw new IllegalStateException(
                    "El equipo no está disponible para préstamo.");
        }

        Prestamo prestamo = new Prestamo();

        prestamo.setIdSolicitud(datos.idSolicitud());
        prestamo.setIdUsuario(solicitud.getIdUsuario().longValue());
        prestamo.setEquipo(equipo);
        prestamo.setFechaEntrega(datos.fechaEntrega());
        prestamo.setFechaDevolucionPrevista(
                datos.fechaDevolucionPrevista());
        prestamo.setObservaciones(datos.observaciones());
        prestamo.setEstado("ACTIVO");

        equipo.setEstado("PRESTADO");
        equipoRepository.save(equipo);

        Prestamo guardado = prestamoRepository.save(prestamo);

        registrarAuditoria(
                idResponsable,
                "ENTREGA",
                "Se registró el préstamo " + guardado.getIdPrestamo());

        return guardado;
    }

    // =========================================
    // REGISTRAR DEVOLUCIÓN
    // =========================================

    @Transactional
    public Prestamo registrarDevolucion(
            Long idPrestamo,
            RegistrarDevolucionRequest datos,
            Long idResponsable) {

        validarResponsable(idResponsable);

        if (idPrestamo == null || idPrestamo <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del préstamo no es válido.");
        }

        if (datos == null
                || datos.fechaDevolucion() == null
                || datos.estadoEquipo() == null
                || datos.estadoEquipo().isBlank()) {

            throw new IllegalArgumentException(
                    "Debe indicar la fecha de devolución y la condición del equipo.");
        }

        Prestamo prestamo = prestamoRepository.findById(idPrestamo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El préstamo no existe."));

        if (!"ACTIVO".equalsIgnoreCase(prestamo.getEstado())) {
            throw new IllegalStateException(
                    "El préstamo ya fue devuelto o no está activo.");
        }

        if (prestamo.getFechaEntrega() == null) {
            throw new IllegalStateException(
                    "El préstamo no tiene una fecha de entrega registrada.");
        }

        if (datos.fechaDevolucion().isBefore(prestamo.getFechaEntrega())) {
            throw new IllegalArgumentException(
                    "La devolución no puede ser anterior a la entrega.");
        }

        if (datos.fechaDevolucion().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "La fecha de devolución no puede estar en el futuro.");
        }

        String condicion = datos.estadoEquipo().trim().toUpperCase();

        if (!List.of(
                "BUENO",
                "DAÑADO",
                "MANTENIMIENTO",
                "PERDIDO"
        ).contains(condicion)) {
            throw new IllegalArgumentException(
                    "Estado inválido. Use BUENO, DAÑADO, MANTENIMIENTO o PERDIDO.");
        }

        Equipo equipo = prestamo.getEquipo();

        if (equipo == null) {
            throw new IllegalStateException(
                    "El préstamo no tiene un equipo asociado.");
        }

        prestamo.setFechaDevolucionReal(datos.fechaDevolucion());
        prestamo.setEstado("DEVUELTO");

        if (datos.observaciones() != null
                && !datos.observaciones().isBlank()) {
            prestamo.setObservaciones(datos.observaciones().trim());
        }

        if ("BUENO".equals(condicion)) {
            equipo.setEstado("DISPONIBLE");
        } else if ("PERDIDO".equals(condicion)) {
            equipo.setEstado("INACTIVO");
        } else {
            equipo.setEstado("MANTENIMIENTO");
        }

        equipoRepository.save(equipo);

        Prestamo actualizado = prestamoRepository.save(prestamo);

        registrarAuditoria(
                idResponsable,
                "DEVOLUCION",
                "Se registró la devolución del préstamo "
                        + idPrestamo + ". Estado recibido: " + condicion);

        if (!"BUENO".equals(condicion)) {

            Novedad novedad = new Novedad();

            novedad.setIdPrestamo(idPrestamo);
            novedad.setTipoNovedad(condicion);

            novedad.setDescripcion(
                    datos.observaciones() == null
                            || datos.observaciones().isBlank()
                            ? "Equipo recibido en estado " + condicion
                            : datos.observaciones().trim());

            novedad.setEstadoEquipo(condicion);

            novedadRepository.save(novedad);
        }

        return actualizado;
    }

    // =========================================
    // REGISTRAR NOVEDAD
    // =========================================

    @Transactional
    public Novedad registrarNovedad(
            RegistrarNovedadRequest datos,
            Long idResponsable) {

        validarResponsable(idResponsable);

        if (datos == null
                || datos.idPrestamo() == null
                || datos.idPrestamo() <= 0
                || datos.tipoNovedad() == null
                || datos.tipoNovedad().isBlank()
                || datos.descripcion() == null
                || datos.descripcion().isBlank()) {

            throw new IllegalArgumentException(
                    "El préstamo, el tipo y la descripción de la novedad son obligatorios.");
        }

        Prestamo prestamo = prestamoRepository
                .findById(datos.idPrestamo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El préstamo no existe."));

        String tipo = datos.tipoNovedad().trim().toUpperCase();

        Novedad novedad = new Novedad();

        novedad.setIdPrestamo(prestamo.getIdPrestamo());
        novedad.setTipoNovedad(tipo);
        novedad.setDescripcion(datos.descripcion().trim());

        String estado = null;

        if (datos.estadoEquipo() != null
                && !datos.estadoEquipo().isBlank()) {

            estado = datos.estadoEquipo().trim().toUpperCase();

            if (!List.of(
                    "BUENO",
                    "DAÑADO",
                    "MANTENIMIENTO",
                    "PERDIDO"
            ).contains(estado)) {
                throw new IllegalArgumentException(
                        "La condición del equipo no es válida.");
            }
        }

        novedad.setEstadoEquipo(estado);

        Novedad guardada = novedadRepository.save(novedad);

        registrarAuditoria(
                idResponsable,
                "NOVEDAD",
                "Se registró una novedad para el préstamo "
                        + prestamo.getIdPrestamo());

        if (estado != null && !"BUENO".equals(estado)) {

            Equipo equipo = prestamo.getEquipo();

            if (equipo == null) {
                throw new IllegalStateException(
                        "El préstamo no tiene un equipo asociado.");
            }

            if ("PERDIDO".equals(estado)) {
                equipo.setEstado("INACTIVO");
            } else {
                equipo.setEstado("MANTENIMIENTO");
            }

            equipoRepository.save(equipo);
        }

        return guardada;
    }

    // =========================================
    // CONSULTAS
    // =========================================

    public List<Prestamo> listarActivos() {
        return prestamoRepository.findByEstadoIgnoreCase("ACTIVO");
    }

    public List<Prestamo> listarHistorial() {
        return prestamoRepository.findAll();
    }

    public List<Prestamo> listarVencidos() {
        return prestamoRepository
                .findByEstadoIgnoreCaseAndFechaDevolucionPrevistaBefore(
                        "ACTIVO", LocalDate.now());
    }

    public List<Prestamo> listarPorUsuario(Long idUsuario) {

        if (idUsuario == null || idUsuario <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del usuario no es válido.");
        }

        return prestamoRepository
                .findByIdUsuarioOrderByFechaEntregaDesc(idUsuario);
    }

    public List<Novedad> listarNovedades(Long idPrestamo) {

        if (idPrestamo == null || idPrestamo <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del préstamo no es válido.");
        }

        return novedadRepository
                .findByIdPrestamoOrderByFechaNovedadDesc(idPrestamo);
    }

    public List<Auditoria> listarAuditoria() {
        return auditoriaRepository.findAllByOrderByFechaDesc();
    }

    // =========================================
    // REPORTE
    // =========================================

    public Map<String, Long> obtenerReporte() {

        Map<String, Long> reporte = new LinkedHashMap<>();

        reporte.put("totalPrestamos", prestamoRepository.count());
        reporte.put("prestamosActivos", (long) listarActivos().size());
        reporte.put("prestamosVencidos", (long) listarVencidos().size());
        reporte.put(
                "prestamosDevueltos",
                (long) prestamoRepository
                        .findByEstadoIgnoreCase("DEVUELTO").size());
        reporte.put("totalNovedades", novedadRepository.count());

        return reporte;
    }

    // =========================================
    // VALIDACIONES Y AUDITORÍA
    // =========================================

    private void validarResponsable(Long idResponsable) {

        if (idResponsable == null || idResponsable <= 0) {
            throw new IllegalArgumentException(
                    "No se pudo identificar al responsable de la operación.");
        }
    }

    private void registrarAuditoria(
            Long idResponsable,
            String accion,
            String descripcion) {

        Auditoria auditoria = new Auditoria();

        auditoria.setIdUsuario(idResponsable);
        auditoria.setAccion(accion);
        auditoria.setDescripcion(descripcion);

        auditoriaRepository.save(auditoria);
    }
}
