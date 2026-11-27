package mx.hotelcolibri.api.exception;

/** Datos inválidos (400) */
public class SolicitudInvalidaException extends RuntimeException {
    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
