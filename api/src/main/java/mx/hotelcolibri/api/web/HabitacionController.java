package mx.hotelcolibri.api.web;

import java.net.URI;
import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.model.Habitacion;
import mx.hotelcolibri.api.service.HabitacionService;
import mx.hotelcolibri.api.web.dto.Requests.HabitacionRequest;

@RestController
@RequestMapping("/api/v1/habitaciones")
@Tag(name = "Habitaciones")
public class HabitacionController {

    private final HabitacionService service;

    public HabitacionController(HabitacionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HabitacionRequest req) {
        Habitacion h = service.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(h.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.habitacion(h));
    }

    @GetMapping
    public Map<String, Object> listar() {
        return JsonLd.listaHabitaciones(service.listar());
    }

    /** Habitaciones activas, con capacidad suficiente y sin reservas que se crucen con el rango. */
    @GetMapping("/disponibles")
    public Map<String, Object> disponibles(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate entrada,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate salida,
            @RequestParam int huespedes) {
        return JsonLd.listaHabitaciones(service.disponibles(entrada, salida, huespedes));
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return JsonLd.habitacion(service.obtener(id));
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable Long id, @Valid @RequestBody HabitacionRequest req) {
        return JsonLd.habitacion(service.actualizar(id, req));
    }

    /** Desactiva la habitación (no se borra: puede tener reservas). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        service.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
