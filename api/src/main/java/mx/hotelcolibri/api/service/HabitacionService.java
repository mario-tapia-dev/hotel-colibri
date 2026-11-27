package mx.hotelcolibri.api.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.exception.ConflictoException;
import mx.hotelcolibri.api.exception.NoEncontradoException;
import mx.hotelcolibri.api.exception.SolicitudInvalidaException;
import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Habitacion;
import mx.hotelcolibri.api.repository.HabitacionRepository;
import mx.hotelcolibri.api.web.dto.Requests.HabitacionRequest;

@Service
public class HabitacionService {

    private final HabitacionRepository habitaciones;

    public HabitacionService(HabitacionRepository habitaciones) {
        this.habitaciones = habitaciones;
    }

    @Transactional
    public Habitacion crear(HabitacionRequest r) {
        if (habitaciones.existsByNumero(r.numero())) {
            throw new ConflictoException("Ya existe la habitación " + r.numero());
        }
        Habitacion h = new Habitacion(r.numero(), r.tipo(), r.capacidad(), r.precioPorNoche());
        h.setActiva(r.activa() == null || r.activa());
        return habitaciones.save(h);
    }

    @Transactional(readOnly = true)
    public Habitacion obtener(Long id) {
        return habitaciones.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la habitación " + id));
    }

    @Transactional(readOnly = true)
    public List<Habitacion> listar() {
        return habitaciones.findAll();
    }

    @Transactional
    public Habitacion actualizar(Long id, HabitacionRequest r) {
        Habitacion h = obtener(id);
        if (!h.getNumero().equals(r.numero()) && habitaciones.existsByNumero(r.numero())) {
            throw new ConflictoException("Ya existe la habitación " + r.numero());
        }
        h.setNumero(r.numero());
        h.setTipo(r.tipo());
        h.setCapacidad(r.capacidad());
        h.setPrecioPorNoche(r.precioPorNoche());
        if (r.activa() != null) {
            h.setActiva(r.activa());
        }
        return habitaciones.save(h);
    }

    /** Regla 5: las habitaciones no se borran, se desactivan. */
    @Transactional
    public void desactivar(Long id) {
        Habitacion h = obtener(id);
        h.setActiva(false);
        habitaciones.save(h);
    }

    @Transactional(readOnly = true)
    public List<Habitacion> disponibles(LocalDate entrada, LocalDate salida, int huespedes) {
        if (!salida.isAfter(entrada)) {
            throw new SolicitudInvalidaException("La fecha de salida debe ser posterior a la de entrada.");
        }
        if (huespedes < 1) {
            throw new SolicitudInvalidaException("El número de huéspedes debe ser al menos 1.");
        }
        return habitaciones.disponibles(entrada, salida, huespedes, EstadoReserva.CANCELADA);
    }
}
