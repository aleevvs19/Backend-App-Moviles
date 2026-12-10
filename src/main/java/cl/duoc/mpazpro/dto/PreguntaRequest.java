package cl.duoc.mpazpro.dto;

public record PreguntaRequest(
        String texto,
        String opcionA,
        String opcionB,
        String opcionC,
        String respuestaCorrecta,
        String explicacion
) {}