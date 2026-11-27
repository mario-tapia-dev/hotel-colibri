package mx.hotelcolibri.api.web;

import java.net.URI;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.model.Huesped;
import mx.hotelcolibri.api.service.HuespedService;
import mx.hotelcolibri.api.web.dto.Requests.HuespedRequest;

@RestController
@RequestMapping("/api/v1/huespedes")
@Tag(name = "Huéspedes")
public class HuespedController {

    private final HuespedService service;

    public HuespedController(HuespedService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HuespedRequest req) {
        Huesped h = service.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(h.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.huesped(h));
    }

    @GetMapping
    public Map<String, Object> listar() {
        return JsonLd.listaHuespedes(service.listar());
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return JsonLd.huesped(service.obtener(id));
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable Long id, @Valid @RequestBody HuespedRequest req) {
        return JsonLd.huesped(service.actualizar(id, req));
    }
}
