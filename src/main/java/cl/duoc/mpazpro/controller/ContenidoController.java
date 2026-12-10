package cl.duoc.mpazpro.controller;

import cl.duoc.mpazpro.dto.CambioEstadoRequest;
import cl.duoc.mpazpro.dto.ContenidoRequest;
import cl.duoc.mpazpro.dto.PreguntaRequest;
import cl.duoc.mpazpro.dto.RespuestaRequest;
import cl.duoc.mpazpro.model.Asignacion;
import cl.duoc.mpazpro.model.Contenido;
import cl.duoc.mpazpro.model.EstadoContenido;
import cl.duoc.mpazpro.model.Pregunta;
import cl.duoc.mpazpro.repository.AsignacionRepository;
import cl.duoc.mpazpro.repository.ContenidoRepository;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/contenidos")
public class ContenidoController {

    private static final Set<String> ASIGNATURAS =
            Set.of("lenguaje", "matematica", "ciencias", "historia");

    private static final Set<String> LETRAS = Set.of("A", "B", "C");

    private static final int MAX_PREGUNTAS = 10;

    private static final Path CARPETA_ARCHIVOS = Path.of("uploads");

    private final ContenidoRepository repositorio;
    private final AsignacionRepository asignaciones;

    public ContenidoController(ContenidoRepository repositorio,
                               AsignacionRepository asignaciones) {
        this.repositorio = repositorio;
        this.asignaciones = asignaciones;
    }

    // Ids de lecciones que el docente ya dejó disponibles para el curso
    private Set<Long> idsDisponibles() {
        String hoy = LocalDate.now().toString();
        return asignaciones.findAll().stream()
                .filter(a -> a.getDisponibleDesde() != null
                        && a.getDisponibleDesde().compareTo(hoy) <= 0)
                .map(Asignacion::getContenidoId)
                .collect(Collectors.toSet());
    }

    @GetMapping
    public List<Contenido> listar(Authentication auth) {
        if (tieneRol(auth, "utp")) {
            return repositorio.findAll();
        }
        if (tieneRol(auth, "docente")) {
            return repositorio.findByEstadoInOrAutorCorreo(
                    List.of(EstadoContenido.AUTORIZADO, EstadoContenido.PUBLICADO),
                    auth.getName());
        }
        // El estudiante ve solo lo publicado y asignado por el docente,
        // sin respuestas correctas ni explicaciones
        Set<Long> disponibles = idsDisponibles();
        return repositorio.findByEstado(EstadoContenido.PUBLICADO).stream()
                .filter(c -> disponibles.contains(c.getId()))
                .map(Contenido::copiaSinRespuesta)
                .toList();
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody ContenidoRequest d, Authentication auth) {
        String problema = validar(d);
        if (problema != null) {
            return error(HttpStatus.BAD_REQUEST, problema);
        }

        Contenido c = new Contenido();
        aplicarDatos(c, d);
        c.setAutorCorreo(auth.getName());

        if (tieneRol(auth, "docente")) {
            c.setAutorPerfil("docente");
            c.setEstado(EstadoContenido.EN_REVISION);
        } else {
            c.setAutorPerfil("utp");
            c.setEstado(EstadoContenido.BORRADOR);
        }
        c.setActualizado(ahora());

        return ResponseEntity.status(HttpStatus.CREATED).body(repositorio.save(c));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> editar(@PathVariable Long id, @RequestBody ContenidoRequest d) {
        Contenido c = repositorio.findById(id).orElse(null);
        if (c == null) {
            return error(HttpStatus.NOT_FOUND, "Contenido no encontrado");
        }
        if (c.getEstado() != EstadoContenido.BORRADOR && c.getEstado() != EstadoContenido.RECHAZADO) {
            return error(HttpStatus.CONFLICT, "Solo se puede editar un borrador o un contenido rechazado");
        }
        String problema = validar(d);
        if (problema != null) {
            return error(HttpStatus.BAD_REQUEST, problema);
        }

        aplicarDatos(c, d);
        c.setEstado(EstadoContenido.BORRADOR);
        c.setObservacion("");
        c.setActualizado(ahora());
        return ResponseEntity.ok(repositorio.save(c));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(@PathVariable Long id, @RequestBody CambioEstadoRequest d) {
        Contenido c = repositorio.findById(id).orElse(null);
        if (c == null) {
            return error(HttpStatus.NOT_FOUND, "Contenido no encontrado");
        }

        String accion = d.accion() == null ? "" : d.accion();
        EstadoContenido desde = c.getEstado();
        EstadoContenido hacia;

        switch (accion) {
            case "enviar-revision" -> hacia = desde == EstadoContenido.BORRADOR ? EstadoContenido.EN_REVISION : null;
            case "aprobar" -> hacia = desde == EstadoContenido.EN_REVISION ? EstadoContenido.AUTORIZADO : null;
            case "rechazar" -> hacia = desde == EstadoContenido.EN_REVISION ? EstadoContenido.RECHAZADO : null;
            case "publicar" -> hacia = desde == EstadoContenido.AUTORIZADO ? EstadoContenido.PUBLICADO : null;
            case "deshabilitar" -> hacia = desde == EstadoContenido.PUBLICADO ? EstadoContenido.DESHABILITADO : null;
            default -> {
                return error(HttpStatus.BAD_REQUEST, "Acción desconocida");
            }
        }

        if (hacia == null) {
            return error(HttpStatus.CONFLICT, "No se puede '" + accion + "' desde el estado " + desde);
        }
        if (hacia == EstadoContenido.RECHAZADO && vacio(d.observacion())) {
            return error(HttpStatus.BAD_REQUEST, "Para rechazar debes indicar una observación");
        }

        c.setEstado(hacia);
        c.setObservacion(d.observacion() == null ? "" : d.observacion().trim());
        c.setActualizado(ahora());
        return ResponseEntity.ok(repositorio.save(c));
    }

    // ---------- Evaluación: el servidor corrige pregunta por pregunta ----------

    @PostMapping("/{id}/responder")
    public ResponseEntity<?> responder(@PathVariable Long id, @RequestBody RespuestaRequest d) {
        Contenido c = repositorio.findById(id).orElse(null);
        if (c == null || c.getEstado() != EstadoContenido.PUBLICADO
                || !idsDisponibles().contains(c.getId())) {
            return error(HttpStatus.NOT_FOUND, "Contenido no disponible");
        }
        if (d.opcion() == null || !LETRAS.contains(d.opcion())) {
            return error(HttpStatus.BAD_REQUEST, "La opción debe ser A, B o C");
        }

        Pregunta pregunta = null;
        if (d.preguntaId() != null) {
            pregunta = c.getPreguntas().stream()
                    .filter(p -> d.preguntaId().equals(p.getId()))
                    .findFirst()
                    .orElse(null);
            if (pregunta == null) {
                return error(HttpStatus.NOT_FOUND, "Pregunta no encontrada");
            }
        } else if (!c.getPreguntas().isEmpty()) {
            pregunta = c.getPreguntas().get(0);
        } else {
            return error(HttpStatus.CONFLICT, "Este contenido no tiene evaluación");
        }

        boolean correcta = pregunta.getRespuestaCorrecta().equals(d.opcion());
        return ResponseEntity.ok(Map.of(
                "correcta", correcta,
                "respuestaCorrecta", pregunta.getRespuestaCorrecta(),
                "explicacion", pregunta.getExplicacion() == null ? "" : pregunta.getExplicacion()
        ));
    }

    // ---------- Archivos adjuntos (imagen o audio) ----------

    @PostMapping("/{id}/archivo")
    public ResponseEntity<?> subirArchivo(@PathVariable Long id,
                                          @RequestParam("archivo") MultipartFile archivo,
                                          Authentication auth) throws IOException {
        Contenido c = repositorio.findById(id).orElse(null);
        if (c == null) {
            return error(HttpStatus.NOT_FOUND, "Contenido no encontrado");
        }

        boolean esUtp = tieneRol(auth, "utp");
        boolean esAutor = c.getAutorCorreo().equals(auth.getName());
        boolean editable = c.getEstado() == EstadoContenido.BORRADOR
                || c.getEstado() == EstadoContenido.EN_REVISION
                || c.getEstado() == EstadoContenido.RECHAZADO;

        if (!esUtp && !(esAutor && editable)) {
            return error(HttpStatus.FORBIDDEN, "No puedes modificar el archivo de este contenido");
        }
        if (archivo.isEmpty()) {
            return error(HttpStatus.BAD_REQUEST, "El archivo está vacío");
        }

        String tipo = archivo.getContentType();
        if (tipo == null || !(tipo.startsWith("image/") || tipo.startsWith("audio/"))) {
            return error(HttpStatus.BAD_REQUEST, "Solo se permiten imágenes o audios");
        }

        Files.createDirectories(CARPETA_ARCHIVOS);
        if (c.getArchivoRuta() != null) {
            Files.deleteIfExists(CARPETA_ARCHIVOS.resolve(c.getArchivoRuta()));
        }

        String nombreDisco = UUID.randomUUID() + extension(archivo.getOriginalFilename());
        Files.copy(archivo.getInputStream(), CARPETA_ARCHIVOS.resolve(nombreDisco),
                StandardCopyOption.REPLACE_EXISTING);

        c.setArchivoNombre(archivo.getOriginalFilename());
        c.setArchivoTipo(tipo);
        c.setArchivoRuta(nombreDisco);
        c.setActualizado(ahora());
        return ResponseEntity.ok(repositorio.save(c));
    }

    @GetMapping("/{id}/archivo")
    public ResponseEntity<?> descargarArchivo(@PathVariable Long id, Authentication auth) {
        Contenido c = repositorio.findById(id).orElse(null);
        if (c == null || c.getArchivoRuta() == null) {
            return error(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }

        boolean esUtp = tieneRol(auth, "utp");
        boolean esAutor = c.getAutorCorreo().equals(auth.getName());
        boolean publicado = c.getEstado() == EstadoContenido.PUBLICADO
                && (!tieneRol(auth, "estudiante") || idsDisponibles().contains(c.getId()));
        boolean autorizado = c.getEstado() == EstadoContenido.AUTORIZADO;

        boolean permitido = esUtp || publicado
                || (tieneRol(auth, "docente") && (esAutor || autorizado));
        if (!permitido) {
            return error(HttpStatus.FORBIDDEN, "No tienes acceso a este archivo");
        }

        Path ruta = CARPETA_ARCHIVOS.resolve(c.getArchivoRuta());
        if (!Files.exists(ruta)) {
            return error(HttpStatus.NOT_FOUND, "El archivo ya no está en el servidor");
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(c.getArchivoTipo()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"contenido-" + c.getId() + extension(c.getArchivoNombre()) + "\"")
                .body(new FileSystemResource(ruta));
    }

    // ---------- Validación y construcción de la lección ----------

    private String validar(ContenidoRequest d) {
        if (d.asignaturaId() == null || !ASIGNATURAS.contains(d.asignaturaId())
                || vacio(d.unidad()) || vacio(d.descripcionOA()) || vacio(d.explicacion())
                || vacio(d.tituloActividad())) {
            return "Faltan datos obligatorios del contenido";
        }

        // Formato nuevo: lista de preguntas
        if (d.preguntas() != null && !d.preguntas().isEmpty()) {
            if (d.preguntas().size() > MAX_PREGUNTAS) {
                return "Máximo " + MAX_PREGUNTAS + " preguntas por contenido";
            }
            int numero = 1;
            for (PreguntaRequest p : d.preguntas()) {
                String problema = validarPregunta(p, numero++);
                if (problema != null) {
                    return problema;
                }
            }
            return null;
        }

        // Formato anterior: una sola pregunta, con alternativas opcionales
        if (vacio(d.pregunta())) {
            return "Faltan datos obligatorios del contenido";
        }
        boolean traeAlternativas = !vacio(d.opcionA()) || !vacio(d.opcionB())
                || !vacio(d.opcionC()) || !vacio(d.respuestaCorrecta());
        if (traeAlternativas) {
            if (vacio(d.opcionA()) || vacio(d.opcionB()) || vacio(d.opcionC())) {
                return "Debes ingresar las tres alternativas";
            }
            if (d.respuestaCorrecta() == null || !LETRAS.contains(d.respuestaCorrecta())) {
                return "La respuesta correcta debe ser A, B o C";
            }
        }
        return null;
    }

    private String validarPregunta(PreguntaRequest p, int numero) {
        if (p == null || vacio(p.texto())) {
            return "La pregunta " + numero + " no tiene texto";
        }
        if (vacio(p.opcionA()) || vacio(p.opcionB()) || vacio(p.opcionC())) {
            return "La pregunta " + numero + " necesita las tres alternativas";
        }
        if (p.respuestaCorrecta() == null || !LETRAS.contains(p.respuestaCorrecta())) {
            return "La pregunta " + numero + " necesita una respuesta correcta (A, B o C)";
        }
        return null;
    }

    private void aplicarDatos(Contenido c, ContenidoRequest d) {
        c.setAsignaturaId(d.asignaturaId());
        c.setUnidad(d.unidad().trim());
        c.setCodigoOA(d.codigoOA() == null ? "" : d.codigoOA().trim());
        c.setDescripcionOA(d.descripcionOA().trim());
        c.setExplicacion(d.explicacion().trim());
        c.setTituloActividad(d.tituloActividad().trim());

        List<Pregunta> nuevas = construirPreguntas(d);

        // Se reutiliza la misma lista para que Hibernate borre las preguntas antiguas
        c.getPreguntas().clear();
        c.getPreguntas().addAll(nuevas);

        if (nuevas.isEmpty()) {
            c.setPregunta(d.pregunta().trim());
            c.setOpcionA(null);
            c.setOpcionB(null);
            c.setOpcionC(null);
            c.setRespuestaCorrecta(null);
        } else {
            Pregunta primera = nuevas.get(0);
            c.setPregunta(vacio(d.pregunta()) ? primera.getTexto() : d.pregunta().trim());
            c.setOpcionA(primera.getOpcionA());
            c.setOpcionB(primera.getOpcionB());
            c.setOpcionC(primera.getOpcionC());
            c.setRespuestaCorrecta(primera.getRespuestaCorrecta());
        }
    }

    private List<Pregunta> construirPreguntas(ContenidoRequest d) {
        List<Pregunta> lista = new ArrayList<>();

        if (d.preguntas() != null && !d.preguntas().isEmpty()) {
            int orden = 1;
            for (PreguntaRequest r : d.preguntas()) {
                lista.add(crearPregunta(r, orden++));
            }
        } else if (!vacio(d.opcionA())) {
            lista.add(crearPregunta(new PreguntaRequest(
                    d.pregunta(), d.opcionA(), d.opcionB(), d.opcionC(),
                    d.respuestaCorrecta(), null), 1));
        }
        return lista;
    }

    private Pregunta crearPregunta(PreguntaRequest r, int orden) {
        Pregunta p = new Pregunta();
        p.setOrden(orden);
        p.setTexto(r.texto().trim());
        p.setOpcionA(r.opcionA().trim());
        p.setOpcionB(r.opcionB().trim());
        p.setOpcionC(r.opcionC().trim());
        p.setRespuestaCorrecta(r.respuestaCorrecta());
        p.setExplicacion(vacio(r.explicacion()) ? null : r.explicacion().trim());
        return p;
    }

    // ---------- Utilidades ----------

    private String extension(String nombre) {
        if (nombre == null) {
            return "";
        }
        int punto = nombre.lastIndexOf('.');
        if (punto < 0) {
            return "";
        }
        String ext = nombre.substring(punto + 1).toLowerCase().replaceAll("[^a-z0-9]", "");
        return (ext.isEmpty() || ext.length() > 5) ? "" : "." + ext;
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + rol));
    }

    private boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private String ahora() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("error", mensaje));
    }
}