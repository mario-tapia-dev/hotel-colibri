package mx.hotelcolibri.api.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import mx.hotelcolibri.api.model.EstadoReserva;
import mx.hotelcolibri.api.model.Habitacion;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long> {

    boolean existsByNumero(String numero);

    /** Bloquea la fila de la habitación mientras se valida el traslape (evita dobles reservas simultáneas). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Habitacion h where h.id = :id")
    Optional<Habitacion> findByIdForUpdate(@Param("id") Long id);

    /** Habitaciones activas, con capacidad suficiente y sin reservas activas que se crucen con el rango. */
    @Query("""
            select h from Habitacion h
            where h.activa = true and h.capacidad >= :huespedes
              and not exists (
                select r.id from Reserva r
                where r.habitacion = h and r.estado <> :cancelada
                  and r.fechaEntrada < :salida and r.fechaSalida > :entrada)
            order by h.numero
            """)
    List<Habitacion> disponibles(@Param("entrada") LocalDate entrada,
                                 @Param("salida") LocalDate salida,
                                 @Param("huespedes") int huespedes,
                                 @Param("cancelada") EstadoReserva cancelada);
}
