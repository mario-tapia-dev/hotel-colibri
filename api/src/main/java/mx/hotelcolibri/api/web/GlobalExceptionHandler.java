package mx.hotelcolibri.api.web;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.ws.client.WebServiceIOException;
import org.springframework.ws.client.WebServiceTransportException;
import org.springframework.ws.soap.client.SoapFaultClientException;

import mx.hotelcolibri.api.exception.ConflictoException;
import mx.hotelcolibri.api.exception.NoEncontradoException;
import mx.hotelcolibri.api.exception.PersistenciaPagoException;
import mx.hotelcolibri.api.exception.ReglaNegocioException;
import mx.hotelcolibri.api.exception.SolicitudInvalidaException;

/**
 * Traduce cada error a un código HTTP con ProblemDetail (RFC 9457), sin trazas internas.
 * Al extender ResponseEntityExceptionHandler, los errores propios de Spring MVC
 * (JSON mal formado, parámetros faltantes o de tipo incorrecto) también salen como ProblemDetail 400.
 * Tabla de la sección 6.5 del enunciado.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Código de Fault SOAP -> estado HTTP. Cualquier otro Fault -> 502. */
    private static final Map<String, HttpStatus> FAULTS = Map.ofEntries(
            Map.entry("Client.MonedaNoSoportada", HttpStatus.BAD_REQUEST),
            Map.entry("Client.MontoInvalido", HttpStatus.BAD_REQUEST),
            Map.entry("Client.RfcInvalido", HttpStatus.BAD_REQUEST),
            Map.entry("Client.PagoRechazado", HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry("Client.TokenInvalido", HttpStatus.UNPROCESSABLE_ENTITY),
            Map.entry("Client.PagoDuplicado", HttpStatus.CONFLICT),
            Map.entry("Client.FacturaDuplicada", HttpStatus.CONFLICT));

    // ------------------------------------------------------------------ errores de la API

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ProblemDetail solicitudInvalida(SolicitudInvalidaException e) {
        return problema(HttpStatus.BAD_REQUEST, "Datos inválidos", e.getMessage());
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ProblemDetail noEncontrado(NoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", e.getMessage());
    }

    @ExceptionHandler(ConflictoException.class)
    public ProblemDetail conflicto(ConflictoException e) {
        return problema(HttpStatus.CONFLICT, "Conflicto", e.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail reglaNegocio(ReglaNegocioException e) {
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Regla de negocio incumplida", e.getMessage());
    }

    /** Red de seguridad: unicidad violada por una carrera entre dos peticiones. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException e) {
        log.warn("Violación de integridad: {}", e.getMostSpecificCause().getMessage());
        return problema(HttpStatus.CONFLICT, "Conflicto", "El dato ya existe o viola una restricción.");
    }

    @ExceptionHandler(PersistenciaPagoException.class)
    public ProblemDetail persistenciaPago(PersistenciaPagoException e) {
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo registrar el pago",
                "El pago no pudo registrarse y se solicitó su reversión. Intente de nuevo.");
    }

    // ------------------------------------------------------------------ errores de los servicios SOAP

    @ExceptionHandler(SoapFaultClientException.class)
    public ProblemDetail soapFault(SoapFaultClientException e) {
        String codigo = e.getFaultCode() != null ? e.getFaultCode().getLocalPart() : "desconocido";
        HttpStatus status = FAULTS.get(codigo);
        if (status == null) {
            log.warn("Fault SOAP inesperado: {} - {}", codigo, e.getFaultStringOrReason());
            return problema(HttpStatus.BAD_GATEWAY, "Error en un servicio interno",
                    "Un servicio interno respondió con un error inesperado.");
        }
        // Los mensajes de los Faults de negocio son seguros de mostrar al cliente.
        ProblemDetail pd = problema(status, titulo(codigo), e.getFaultStringOrReason());
        pd.setType(URI.create("urn:hotelcolibri:error:" + codigo));
        return pd;
    }

    @ExceptionHandler(WebServiceIOException.class)
    public ProblemDetail servicioCaido(WebServiceIOException e) {
        log.error("Servicio SOAP no disponible: {}", e.getMessage());
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible",
                "Un servicio necesario no está disponible por el momento. Intente más tarde.");
    }

    @ExceptionHandler(WebServiceTransportException.class)
    public ProblemDetail errorDeTransporte(WebServiceTransportException e) {
        log.error("Error HTTP del servicio SOAP: {}", e.getMessage());
        return problema(HttpStatus.BAD_GATEWAY, "Error en un servicio interno",
                "Un servicio interno respondió de forma inválida.");
    }

    // ------------------------------------------------------------------ validación de Bean Validation

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "Hay campos faltantes o con formato incorrecto.");
        pd.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(pd);
    }

    // ------------------------------------------------------------------ auxiliares

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detalle);
        pd.setTitle(titulo);
        return pd;
    }

    /** "Client.MonedaNoSoportada" -> "Moneda no soportada" */
    private static String titulo(String codigoFault) {
        String nombre = codigoFault.substring(codigoFault.indexOf('.') + 1);
        String frase = nombre.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
        return Character.toUpperCase(frase.charAt(0)) + frase.substring(1);
    }
}
