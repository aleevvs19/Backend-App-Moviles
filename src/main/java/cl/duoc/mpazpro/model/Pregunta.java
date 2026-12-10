package cl.duoc.mpazpro.model;

import jakarta.persistence.*;

@Entity
@Table(name = "preguntas")
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int orden;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false, length = 300)
    private String opcionA;

    @Column(nullable = false, length = 300)
    private String opcionB;

    @Column(nullable = false, length = 300)
    private String opcionC;

    @Column(nullable = false, length = 1)
    private String respuestaCorrecta;

    @Column(length = 500)
    private String explicacion;

    public Pregunta() {}

    /** Copia para estudiantes: sin la respuesta correcta ni la explicación. */
    public Pregunta copiaSinRespuesta() {
        Pregunta p = new Pregunta();
        p.id = id;
        p.orden = orden;
        p.texto = texto;
        p.opcionA = opcionA;
        p.opcionB = opcionB;
        p.opcionC = opcionC;
        p.respuestaCorrecta = null;
        p.explicacion = null;
        return p;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public String getOpcionA() { return opcionA; }
    public void setOpcionA(String opcionA) { this.opcionA = opcionA; }

    public String getOpcionB() { return opcionB; }
    public void setOpcionB(String opcionB) { this.opcionB = opcionB; }

    public String getOpcionC() { return opcionC; }
    public void setOpcionC(String opcionC) { this.opcionC = opcionC; }

    public String getRespuestaCorrecta() { return respuestaCorrecta; }
    public void setRespuestaCorrecta(String respuestaCorrecta) { this.respuestaCorrecta = respuestaCorrecta; }

    public String getExplicacion() { return explicacion; }
    public void setExplicacion(String explicacion) { this.explicacion = explicacion; }
}