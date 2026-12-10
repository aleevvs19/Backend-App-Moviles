package cl.duoc.mpazpro.dto;

import java.util.List;

public record ContenidoRequest(
        String asignaturaId,
        String unidad,
        String codigoOA,
        String descripcionOA,
        String explicacion,
        String tituloActividad,
        String pregunta,
        String opcionA,
        String opcionB,
        String opcionC,
        String respuestaCorrecta,
        List<PreguntaRequest> preguntas
) {}