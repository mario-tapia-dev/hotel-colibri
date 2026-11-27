package mx.hotelcolibri.api.exception;

/** Conflicto con el estado actual (409) */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
