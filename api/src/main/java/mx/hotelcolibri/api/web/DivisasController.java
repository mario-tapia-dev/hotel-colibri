package mx.hotelcolibri.api.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import mx.hotelcolibri.api.soap.DivisasSoapClient;

@RestController
@RequestMapping("/api/v1/divisas")
@Tag(name = "Divisas")
public class DivisasController {

    private final DivisasSoapClient divisas;

    public DivisasController(DivisasSoapClient divisas) {
        this.divisas = divisas;
    }

    /** URI fija del proyecto: monedas disponibles. */
    @GetMapping
    public Map<String, List<String>> monedas() {
        return Map.of("monedas", divisas.listarMonedas());
    }
}
