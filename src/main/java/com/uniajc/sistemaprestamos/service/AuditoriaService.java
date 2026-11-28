
package com.uniajc.sistemaprestamos.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.uniajc.sistemaprestamos.entity.Auditoria;
import com.uniajc.sistemaprestamos.repository.AuditoriaRepository;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(AuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    public Auditoria registrarAccion(Long idUsuario, String accion, String descripcion) {

        Auditoria auditoria = new Auditoria();

        auditoria.setIdUsuario(idUsuario);
        auditoria.setAccion(accion);
        auditoria.setDescripcion(descripcion);

        return auditoriaRepository.save(auditoria);
    }

    public List<Auditoria> listarAuditorias() {
        return auditoriaRepository.findAllByOrderByFechaDesc();
    }
}
