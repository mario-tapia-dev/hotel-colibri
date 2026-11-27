package mx.hotelcolibri.api.exception;

/** Regla de negocio incumplida (422) */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
