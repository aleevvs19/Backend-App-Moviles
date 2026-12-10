package cl.duoc.mpazpro.model;

import jakarta.persistence.*;

@Entity
@Table(name = "asignaciones")
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long contenidoId;

    @Column(nullable = false)
    private String docenteCorreo;

    // Formato AAAA-MM-DD
    @Column(nullable = false, length = 10)
    private String disponibleDesde;

    @Column(nullable = false)
    private int maxIntentos;

    public Asignacion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getContenidoId() { return contenidoId; }
    public void setContenidoId(Long contenidoId) { this.contenidoId = contenidoId; }

    public String getDocenteCorreo() { return docenteCorreo; }
    public void setDocenteCorreo(String docenteCorreo) { this.docenteCorreo = docenteCorreo; }

    public String getDisponibleDesde() { return disponibleDesde; }
    public void setDisponibleDesde(String disponibleDesde) { this.disponibleDesde = disponibleDesde; }

    public int getMaxIntentos() { return maxIntentos; }
    public void setMaxIntentos(int maxIntentos) { this.maxIntentos = maxIntentos; }
}