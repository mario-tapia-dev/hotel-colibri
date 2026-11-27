package mx.hotelcolibri.api.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import mx.hotelcolibri.api.model.Habitacion;
import mx.hotelcolibri.api.model.TipoHabitacion;
import mx.hotelcolibri.api.repository.HabitacionRepository;

/** Al arrancar, si no hay habitaciones, carga las iniciales del enunciado (6.1). */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final HabitacionRepository habitaciones;

    public DatosIniciales(HabitacionRepository habitaciones) {
        this.habitaciones = habitaciones;
    }

    @Override
    public void run(String... args) {
        if (habitaciones.count() == 0) {
            habitaciones.saveAll(List.of(
                    new Habitacion("101", TipoHabitacion.SENCILLA, 1, new BigDecimal("1200.00")),
                    new Habitacion("102", TipoHabitacion.DOBLE, 2, new BigDecimal("1800.00")),
                    new Habitacion("201", TipoHabitacion.SUITE, 4, new BigDecimal("3500.00"))));
        }
    }
}
