package mx.hotelcolibri.api.web;

import java.net.URI;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Reserva;
import mx.hotelcolibri.api.service.ReservaService;
import mx.hotelcolibri.api.web.dto.Requests.FacturaRequest;
import mx.hotelcolibri.api.web.dto.Requests.PagoRequest;
import mx.hotelcolibri.api.web.dto.Requests.ReservaRequest;

/**
 * Los eventos del ciclo de vida son sub-recursos (sustantivos): pago, factura, cancelacion,
 * llegada y salida. Cada POST crea ese hecho sobre la reserva y devuelve la reserva actualizada.
 */
@RestController
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservas")
public class ReservaController {

    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody ReservaRequest req) {
        Reserva r = service.crear(req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(r.getId()).toUri();
        return ResponseEntity.created(location).body(JsonLd.reserva(r));
    }

    /** Filtros opcionales: ?estado=CONFIRMADA&huespedId=3 */
    @GetMapping
    public Map<String, Object> listar(@RequestParam(required = false) EstadoReserva estado,
                                      @RequestParam(required = false) Long huespedId) {
        return JsonLd.listaReservas(service.listar(estado, huespedId));
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return JsonLd.reserva(service.obtener(id));
    }

    /** URI fija del proyecto. Ej.: /api/v1/reservas/15/cotizacion?moneda=USD */
    @GetMapping("/{id}/cotizacion")
    public Map<String, Object> cotizacion(@PathVariable Long id, @RequestParam String moneda) {
        return JsonLd.cotizacion(service.cotizar(id, moneda), moneda);
    }

    @PostMapping("/{id}/pago")
    public Map<String, Object> pagar(@PathVariable Long id, @Valid @RequestBody PagoRequest req) {
        return JsonLd.reserva(service.pagar(id, req));
    }

    @PostMapping("/{id}/factura")
    public Map<String, Object> facturar(@PathVariable Long id, @Valid @RequestBody FacturaRequest req) {
        return JsonLd.reserva(service.facturar(id, req));
    }

    @PostMapping("/{id}/cancelacion")
    public Map<String, Object> cancelar(@PathVariable Long id) {
        return JsonLd.reserva(service.cancelar(id));
    }

    @PostMapping("/{id}/llegada")
    public Map<String, Object> llegada(@PathVariable Long id) {
        return JsonLd.reserva(service.registrarLlegada(id));
    }

    @PostMapping("/{id}/salida")
    public Map<String, Object> salida(@PathVariable Long id) {
        return JsonLd.reserva(service.registrarSalida(id));
    }
}
