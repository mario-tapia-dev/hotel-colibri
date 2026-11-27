package mx.hotelcolibri.api.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import mx.hotelcolibri.api.exception.ConflictoException;
import mx.hotelcolibri.api.exception.NoEncontradoException;
import mx.hotelcolibri.api.exception.PersistenciaPagoException;
import mx.hotelcolibri.api.exception.ReglaNegocioException;
import mx.hotelcolibri.api.exception.SolicitudInvalidaException;
import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Habitacion;
import mx.hotelcolibri.api.model.Huesped;
import mx.hotelcolibri.api.model.Reserva;
import mx.hotelcolibri.api.repository.HabitacionRepository;
import mx.hotelcolibri.api.repository.HuespedRepository;
import mx.hotelcolibri.api.repository.ReservaRepository;
import mx.hotelcolibri.api.soap.DivisasSoapClient;
import mx.hotelcolibri.api.soap.PagosSoapClient;
import mx.hotelcolibri.api.web.dto.Requests.FacturaRequest;
import mx.hotelcolibri.api.web.dto.Requests.PagoRequest;
import mx.hotelcolibri.api.web.dto.Requests.ReservaRequest;

/**
 * Reglas de negocio (sección 6.2), ciclo de vida (6.3) y composición de los
 * servicios SOAP (pagar, cancelar, facturar).
 */
@Service
public class ReservaService {

    private static final Logger log = LoggerFactory.getLogger(ReservaService.class);
    private static final String MXN = "MXN";

    private final ReservaRepository reservas;
    private final HabitacionRepository habitaciones;
    private final HuespedRepository huespedes;
    private final DivisasSoapClient divisas;
    private final PagosSoapClient pagos;

    public ReservaService(ReservaRepository reservas, HabitacionRepository habitaciones,
                          HuespedRepository huespedes, DivisasSoapClient divisas, PagosSoapClient pagos) {
        this.reservas = reservas;
        this.habitaciones = habitaciones;
        this.huespedes = huespedes;
        this.divisas = divisas;
        this.pagos = pagos;
    }

    // ------------------------------------------------------------------ crear / consultar

    /**
     * Crea una reserva PENDIENTE. Orden de validación: fechas (400), existencia (404),
     * habitación inactiva y capacidad (422) y, al final, traslape (409).
     * La fila de la habitación se bloquea para que dos reservas simultáneas no se crucen.
     */
    @Transactional
    public Reserva crear(ReservaRequest r) {
        if (!r.fechaSalida().isAfter(r.fechaEntrada())) {
            throw new SolicitudInvalidaException("La fecha de salida debe ser posterior a la de entrada.");
        }
        if (r.fechaEntrada().isBefore(LocalDate.now())) {
            throw new SolicitudInvalidaException("La fecha de entrada no puede estar en el pasado.");
        }
        Huesped huesped = huespedes.findById(r.huespedId())
                .orElseThrow(() -> new NoEncontradoException("No existe el huésped " + r.huespedId()));
        Habitacion habitacion = habitaciones.findByIdForUpdate(r.habitacionId())
                .orElseThrow(() -> new NoEncontradoException("No existe la habitación " + r.habitacionId()));

        if (!habitacion.isActiva()) {
            throw new ReglaNegocioException("La habitación " + habitacion.getNumero() + " está inactiva.");
        }
        if (r.numeroHuespedes() > habitacion.getCapacidad()) {
            throw new ReglaNegocioException("Capacidad excedida: la habitación " + habitacion.getNumero()
                    + " admite máximo " + habitacion.getCapacidad() + " huéspedes.");
        }
        if (reservas.existeTraslape(habitacion.getId(), r.fechaEntrada(), r.fechaSalida(), EstadoReserva.CANCELADA)) {
            throw new ConflictoException("La habitación " + habitacion.getNumero()
                    + " ya está ocupada en esas fechas.");
        }

        long noches = ChronoUnit.DAYS.between(r.fechaEntrada(), r.fechaSalida());
        Reserva reserva = new Reserva();
        reserva.setHuesped(huesped);
        reserva.setHabitacion(habitacion);
        reserva.setFechaEntrada(r.fechaEntrada());
        reserva.setFechaSalida(r.fechaSalida());
        reserva.setNumeroHuespedes(r.numeroHuespedes());
        reserva.setEstado(EstadoReserva.PENDIENTE);
        // Regla 4: total = noches x precio por noche, calculado por el servidor
        reserva.setTotalMxn(habitacion.getPrecioPorNoche()
                .multiply(BigDecimal.valueOf(noches)).setScale(2, RoundingMode.HALF_UP));
        return reservas.save(reserva);
    }

    @Transactional(readOnly = true)
    public Reserva obtener(Long id) {
        return reservas.findById(id)
                .orElseThrow(() -> new NoEncontradoException("No existe la reserva " + id));
    }

    @Transactional(readOnly = true)
    public List<Reserva> listar(EstadoReserva estado, Long huespedId) {
        if (estado != null && huespedId != null) {
            return reservas.findByEstadoAndHuespedIdOrderByIdAsc(estado, huespedId);
        }
        if (estado != null) {
            return reservas.findByEstadoOrderByIdAsc(estado);
        }
        if (huespedId != null) {
            return reservas.findByHuespedIdOrderByIdAsc(huespedId);
        }
        return reservas.findAllByOrderByIdAsc();
    }

    // ------------------------------------------------------------------ cotizar

    /** Total de la reserva en otra moneda (Divisas.convertir). Si es MXN no se llama al servicio. */
    public BigDecimal cotizar(Long id, String moneda) {
        Reserva reserva = obtener(id);
        return convertirTotal(reserva.getTotalMxn(), normalizar(moneda));
    }

    // ------------------------------------------------------------------ pagar (composición)

    /**
     * 1) verifica PENDIENTE  2) convierte con Divisas si la moneda no es MXN
     * 3) cobra con Pagos.autorizarPago (referencia RES-{id})  4) guarda y confirma.
     * Si falla un paso previo al cobro, la reserva sigue PENDIENTE. Si el cobro se aprueba pero
     * falla el guardado, se compensa reembolsando el pago (patrón de compensación).
     * No es @Transactional a propósito: así la excepción del guardado se captura aquí.
     */
    public Reserva pagar(Long id, PagoRequest req) {
        Reserva reserva = obtener(id);
        if (reserva.getEstado() != EstadoReserva.PENDIENTE) {
            throw new ConflictoException("La reserva está " + reserva.getEstado()
                    + ": solo se puede pagar una reserva PENDIENTE.");
        }
        String moneda = normalizar(req.moneda());
        BigDecimal monto = convertirTotal(reserva.getTotalMxn(), moneda);

        String folio = pagos.autorizarPago("RES-" + id, monto, moneda, req.tokenTarjeta());

        try {
            reserva.setFolioPago(folio);
            reserva.setMonedaPago(moneda);
            reserva.setMontoPagado(monto);
            reserva.setEstado(EstadoReserva.CONFIRMADA);
            return reservas.save(reserva);
        } catch (RuntimeException e) {
            log.error("Cobro {} aprobado pero no se pudo guardar la reserva {}; se intenta reembolsar", folio, id, e);
            try {
                pagos.reembolsarPago(folio);
            } catch (RuntimeException ex) {
                log.error("COMPENSACIÓN FALLIDA: reembolsar manualmente el pago {} (reserva {})", folio, id, ex);
            }
            throw new PersistenciaPagoException("No se pudo registrar el pago de la reserva " + id, e);
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    /** PENDIENTE -> CANCELADA; CONFIRMADA -> CANCELADA y se reembolsa el pago (Pagos.reembolsarPago). */
    public Reserva cancelar(Long id) {
        Reserva reserva = obtener(id);
        switch (reserva.getEstado()) {
            case PENDIENTE -> { /* nada que reembolsar */ }
            case CONFIRMADA -> pagos.reembolsarPago(reserva.getFolioPago());
            default -> throw new ConflictoException("No se puede cancelar una reserva " + reserva.getEstado() + ".");
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        return reservas.save(reserva);
    }

    /** Check-in: CONFIRMADA -> EN_CURSO. */
    @Transactional
    public Reserva registrarLlegada(Long id) {
        return transicionar(id, EstadoReserva.CONFIRMADA, EstadoReserva.EN_CURSO, "registrar la llegada");
    }

    /** Check-out: EN_CURSO -> FINALIZADA. */
    @Transactional
    public Reserva registrarSalida(Long id) {
        return transicionar(id, EstadoReserva.EN_CURSO, EstadoReserva.FINALIZADA, "registrar la salida");
    }

    // ------------------------------------------------------------------ facturar

    /** Solo CONFIRMADA, EN_CURSO o FINALIZADA, y una sola vez (Pagos.emitirFactura). */
    public Reserva facturar(Long id, FacturaRequest req) {
        Reserva reserva = obtener(id);
        EstadoReserva estado = reserva.getEstado();
        if (estado != EstadoReserva.CONFIRMADA && estado != EstadoReserva.EN_CURSO
                && estado != EstadoReserva.FINALIZADA) {
            throw new ConflictoException("Solo se factura una reserva pagada; la reserva está " + estado + ".");
        }
        if (reserva.getFolioFactura() != null) {
            throw new ConflictoException("La reserva ya tiene la factura " + reserva.getFolioFactura() + ".");
        }
        String folioFactura = pagos.emitirFactura(reserva.getFolioPago(), req.rfc(), req.razonSocial());
        reserva.setFolioFactura(folioFactura);
        return reservas.save(reserva);
    }

    // ------------------------------------------------------------------ auxiliares

    private Reserva transicionar(Long id, EstadoReserva desde, EstadoReserva hacia, String accion) {
        Reserva reserva = obtener(id);
        if (reserva.getEstado() != desde) {
            throw new ConflictoException("No se puede " + accion + ": la reserva está " + reserva.getEstado()
                    + " y debe estar " + desde + ".");
        }
        reserva.setEstado(hacia);
        return reservas.save(reserva);
    }

    private BigDecimal convertirTotal(BigDecimal totalMxn, String moneda) {
        if (MXN.equals(moneda)) {
            return totalMxn;
        }
        return divisas.convertir(totalMxn, MXN, moneda);
    }

    private static String normalizar(String moneda) {
        return moneda == null ? "" : moneda.trim().toUpperCase(Locale.ROOT);
    }
}
