package mx.hotelcolibri.api.web;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Habitacion;
import mx.hotelcolibri.api.model.Huesped;
import mx.hotelcolibri.api.model.Reserva;

/**
 * Representaciones JSON-LD con el vocabulario de schema.org (sección 6.6).
 * Propiedades propias (documentar en el glosario): estadoHotel, folioPago, monedaPago,
 * montoPagado, folioFactura (reserva) y tipoHabitacion, activa (habitación).
 */
public final class JsonLd {

    private static final String CONTEXT = "https://schema.org";

    private JsonLd() { }

    // ------------------------------------------------------------------ reserva

    public static Map<String, Object> reserva(Reserva r) {
        return conContexto(reservaNodo(r));
    }

    static Map<String, Object> reservaNodo(Reserva r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@type", "LodgingReservation");
        m.put("@id", url("/api/v1/reservas/{id}", r.getId()));
        m.put("reservationId", "RES-" + r.getId());
        m.put("reservationStatus", estadoSchema(r.getEstado()));
        m.put("checkinTime", r.getFechaEntrada().toString());
        m.put("checkoutTime", r.getFechaSalida().toString());
        m.put("numAdults", r.getNumeroHuespedes());
        m.put("underName", personaNodo(r.getHuesped(), false));
        Map<String, Object> cuarto = new LinkedHashMap<>();
        cuarto.put("@type", "HotelRoom");
        cuarto.put("identifier", r.getHabitacion().getNumero());
        cuarto.put("name", nombreHabitacion(r.getHabitacion()));
        m.put("reservationFor", cuarto);
        m.put("totalPrice", r.getTotalMxn());
        m.put("priceCurrency", "MXN");
        m.put("estadoHotel", r.getEstado().name());
        if (r.getFolioPago() != null) {
            m.put("folioPago", r.getFolioPago());
            m.put("monedaPago", r.getMonedaPago());
            m.put("montoPagado", r.getMontoPagado());
        }
        if (r.getFolioFactura() != null) {
            m.put("folioFactura", r.getFolioFactura());
        }
        return m;
    }

    private static String estadoSchema(EstadoReserva e) {
        return switch (e) {
            case PENDIENTE -> "https://schema.org/ReservationPending";
            case CANCELADA -> "https://schema.org/ReservationCancelled";
            case CONFIRMADA, EN_CURSO, FINALIZADA -> "https://schema.org/ReservationConfirmed";
        };
    }

    // ------------------------------------------------------------------ habitación

    public static Map<String, Object> habitacion(Habitacion h) {
        return conContexto(habitacionNodo(h));
    }

    static Map<String, Object> habitacionNodo(Habitacion h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@type", "HotelRoom");
        m.put("@id", url("/api/v1/habitaciones/{id}", h.getId()));
        m.put("identifier", h.getNumero());
        m.put("name", nombreHabitacion(h));
        Map<String, Object> ocupacion = new LinkedHashMap<>();
        ocupacion.put("@type", "QuantitativeValue");
        ocupacion.put("maxValue", h.getCapacidad());
        m.put("occupancy", ocupacion);
        Map<String, Object> oferta = new LinkedHashMap<>();
        oferta.put("@type", "Offer");
        oferta.put("price", h.getPrecioPorNoche());
        oferta.put("priceCurrency", "MXN");
        m.put("offers", oferta);
        m.put("tipoHabitacion", h.getTipo().name());
        m.put("activa", h.isActiva());
        return m;
    }

    private static String nombreHabitacion(Habitacion h) {
        return "Habitación " + h.getNumero() + " · " + h.getTipo();
    }

    // ------------------------------------------------------------------ huésped

    public static Map<String, Object> huesped(Huesped h) {
        return conContexto(personaNodo(h, true));
    }

    static Map<String, Object> personaNodo(Huesped h, boolean completo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@type", "Person");
        if (completo) {
            m.put("@id", url("/api/v1/huespedes/{id}", h.getId()));
            m.put("identifier", String.valueOf(h.getId()));
        }
        m.put("name", h.getNombre());
        m.put("email", h.getCorreo());
        if (completo && h.getTelefono() != null) {
            m.put("telephone", h.getTelefono());
        }
        return m;
    }

    // ------------------------------------------------------------------ cotización

    public static Map<String, Object> cotizacion(BigDecimal precio, String moneda) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@type", "PriceSpecification");
        m.put("price", precio);
        m.put("priceCurrency", moneda.trim().toUpperCase());
        return conContexto(m);
    }

    // ------------------------------------------------------------------ listas

    public static Map<String, Object> listaReservas(List<Reserva> items) {
        return lista(items, JsonLd::reservaNodo);
    }

    public static Map<String, Object> listaHabitaciones(List<Habitacion> items) {
        return lista(items, JsonLd::habitacionNodo);
    }

    public static Map<String, Object> listaHuespedes(List<Huesped> items) {
        return lista(items, h -> personaNodo(h, true));
    }

    private static <T> Map<String, Object> lista(List<T> items, Function<T, Map<String, Object>> nodo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@context", CONTEXT);
        m.put("@type", "ItemList");
        m.put("numberOfItems", items.size());
        m.put("itemListElement", items.stream().map(nodo).toList());
        return m;
    }

    // ------------------------------------------------------------------ utilidades

    private static Map<String, Object> conContexto(Map<String, Object> nodo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("@context", CONTEXT);
        m.putAll(nodo);
        return m;
    }

    private static String url(String plantilla, Object id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(plantilla).buildAndExpand(id).toUriString();
    }
}
