package mx.hotelcolibri.api.exception;

/** El cobro se aprobó pero no se pudo guardar en la base de datos (el cobro se intentó revertir). */
public class PersistenciaPagoException extends RuntimeException {
    public PersistenciaPagoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
