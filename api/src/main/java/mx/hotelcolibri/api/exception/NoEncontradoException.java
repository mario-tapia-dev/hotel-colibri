package mx.hotelcolibri.api.exception;

/** Recurso inexistente (404) */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
