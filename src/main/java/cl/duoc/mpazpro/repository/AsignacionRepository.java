package cl.duoc.mpazpro.repository;

import cl.duoc.mpazpro.model.Asignacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AsignacionRepository extends JpaRepository<Asignacion, Long> {

    Optional<Asignacion> findByContenidoId(Long contenidoId);
}