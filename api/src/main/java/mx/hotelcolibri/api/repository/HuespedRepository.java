package mx.hotelcolibri.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import mx.hotelcolibri.api.model.Huesped;

public interface HuespedRepository extends JpaRepository<Huesped, Long> {

    boolean existsByCorreoIgnoreCase(String correo);
}
