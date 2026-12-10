package cl.duoc.mpazpro.controller;

import cl.duoc.mpazpro.dto.AsignacionRequest;
import cl.duoc.mpazpro.model.Asignacion;
import cl.duoc.mpazpro.model.Contenido;
import cl.duoc.mpazpro.model.EstadoContenido;
import cl.duoc.mpazpro.repository.AsignacionRepository;
import cl.duoc.mpazpro.repository.ContenidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/asignaciones")
public class AsignacionController {

    private final AsignacionRepository asignaciones;
    private final ContenidoRepository contenidos;

    public AsignacionController(AsignacionRepository asignaciones,
                                ContenidoRepository contenidos) {
        this.asignaciones = asignaciones;
        this.contenidos = contenidos;
    }

    @GetMapping
    public List<Asignacion> listar() {
        return asignaciones.findAll();
    }

    @PutMapping("/{contenidoId}")
    public ResponseEntity<?> asignar(@PathVariable Long contenidoId,
                                     @RequestBody AsignacionRequest d,
                                     Authentication auth) {

        Contenido c = contenidos.findById(contenidoId).orElse(null);
        if (c == null) {
            return error(HttpStatus.NOT_FOUND, "Lección no encontrada");
        }
        if (c.getEstado() != EstadoContenido.AUTORIZADO
                && c.getEstado() != EstadoContenido.PUBLICADO) {
            return error(HttpStatus.CONFLICT,
                    "Solo se pueden asignar lecciones autorizadas por UTP");
        }

        if (d.disponibleDesde() == null) {
            return error(HttpStatus.BAD_REQUEST, "Falta la fecha de disponibilidad");
        }
        try {
            LocalDate.parse(d.disponibleDesde());
        } catch (DateTimeParseException e) {
            return error(HttpStatus.BAD_REQUEST, "Fecha inválida, usa AAAA-MM-DD");
        }

        if (d.maxIntentos() == null || d.maxIntentos() < 1 || d.maxIntentos() > 5) {
            return error(HttpStatus.BAD_REQUEST,
                    "Los intentos deben estar entre 1 y 5");
        }

        Asignacion a = asignaciones.findByContenidoId(contenidoId)
                .orElseGet(Asignacion::new);
        a.setContenidoId(contenidoId);
        a.setDocenteCorreo(auth.getName());
        a.setDisponibleDesde(d.disponibleDesde());
        a.setMaxIntentos(d.maxIntentos());
        return ResponseEntity.ok(asignaciones.save(a));
    }

    @DeleteMapping("/{contenidoId}")
    public ResponseEntity<?> quitar(@PathVariable Long contenidoId) {
        asignaciones.findByContenidoId(contenidoId).ifPresent(asignaciones::delete);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("error", mensaje));
    }
}