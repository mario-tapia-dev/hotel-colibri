package mx.hotelcolibri.api.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mx.hotelcolibri.api.model.TipoHabitacion;

/** Cuerpos de entrada de la API (JSON simple). Las respuestas salen en JSON-LD. */
public final class Requests {

    private Requests() { }

    public record HabitacionRequest(
            @NotBlank @Size(max = 10) String numero,
            @NotNull TipoHabitacion tipo,
            @NotNull @Min(1) Integer capacidad,
            @NotNull @DecimalMin(value = "0.01") BigDecimal precioPorNoche,
            Boolean activa) { }

    public record HuespedRequest(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 160) @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$",
                    message = "debe ser un correo electrónico válido") String correo,
            @Size(max = 30) String telefono) { }

    /** El cliente nunca envía el precio ni el total: los calcula el servidor. */
    public record ReservaRequest(
            @NotNull Long huespedId,
            @NotNull Long habitacionId,
            @NotNull @FutureOrPresent LocalDate fechaEntrada,
            @NotNull LocalDate fechaSalida,
            @NotNull @Min(1) Integer numeroHuespedes) { }

    public record PagoRequest(
            @NotBlank String moneda,
            @NotBlank String tokenTarjeta) { }

    public record FacturaRequest(
            @NotBlank String rfc,
            @NotBlank String razonSocial) { }
}
