package mx.hotelcolibri.api.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /** ¿Hay una reserva activa (no cancelada) de la habitación que se cruce? Salida = entrada NO es cruce. */
    @Query("""
            select case when count(r) > 0 then true else false end
            from Reserva r
            where r.habitacion.id = :habitacionId and r.estado <> :cancelada
              and r.fechaEntrada < :salida and r.fechaSalida > :entrada
            """)
    boolean existeTraslape(@Param("habitacionId") Long habitacionId,
                           @Param("entrada") LocalDate entrada,
                           @Param("salida") LocalDate salida,
                           @Param("cancelada") EstadoReserva cancelada);

    List<Reserva> findAllByOrderByIdAsc();

    List<Reserva> findByEstadoOrderByIdAsc(EstadoReserva estado);

    List<Reserva> findByHuespedIdOrderByIdAsc(Long huespedId);

    List<Reserva> findByEstadoAndHuespedIdOrderByIdAsc(EstadoReserva estado, Long huespedId);
}
