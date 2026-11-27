package mx.hotelcolibri.api.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.exception.ConflictoException;
import mx.hotelcolibri.api.exception.NoEncontradoException;
import mx.hotelcolibri.api.model.Huesped;
import mx.hotelcolibri.api.repository.HuespedRepository;
import mx.hotelcolibri.api.web.dto.Requests.HuespedRequest;

@Service
public class HuespedService {

    private final HuespedRepository huespedes;

    public HuespedService(HuespedRepository huespedes) {
        this.huespedes = huespedes;
    }

    @Transactional
    public Huesped crear(HuespedRequest r) {
        if (huespedes.existsByCorreoIgnoreCase(r.correo())) {
            throw new ConflictoException("Ya existe un huésped con el correo " + r.correo());
        }
        return huespedes.save(new Huesped(r.nombre(), r.correo(), r.telefono()));
    }

    @Transactional(readOnly = true)
    public Huesped obtener(Long id) {
        return huespedes.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe el huésped " + id));
    }

    @Transactional(readOnly = true)
    public List<Huesped> listar() {
        return huespedes.findAll();
    }

    @Transactional
    public Huesped actualizar(Long id, HuespedRequest r) {
        Huesped h = obtener(id);
        if (!h.getCorreo().equalsIgnoreCase(r.correo()) && huespedes.existsByCorreoIgnoreCase(r.correo())) {
            throw new ConflictoException("Ya existe un huésped con el correo " + r.correo());
        }
        h.setNombre(r.nombre());
        h.setCorreo(r.correo());
        h.setTelefono(r.telefono());
        return huespedes.save(h);
    }
}
