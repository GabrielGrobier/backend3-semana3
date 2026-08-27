package cl.translog.batch.domain;

public class Trip {

    private Long id;
    private String vehiculo;
    private String conductor;
    private Double kilometros;
    private Integer minutos;
    private Double combustible;
    private String estado;
    private Double velocidadPromedio;
    private Double rendimientoCombustible;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVehiculo() {
        return vehiculo;
    }

    public void setVehiculo(String vehiculo) {
        this.vehiculo = vehiculo;
    }

    public String getConductor() {
        return conductor;
    }

    public void setConductor(String conductor) {
        this.conductor = conductor;
    }

    public Double getKilometros() {
        return kilometros;
    }

    public void setKilometros(Double kilometros) {
        this.kilometros = kilometros;
    }

    public Integer getMinutos() {
        return minutos;
    }

    public void setMinutos(Integer minutos) {
        this.minutos = minutos;
    }

    public Double getCombustible() {
        return combustible;
    }

    public void setCombustible(Double combustible) {
        this.combustible = combustible;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Double getVelocidadPromedio() {
        return velocidadPromedio;
    }

    public void setVelocidadPromedio(Double velocidadPromedio) {
        this.velocidadPromedio = velocidadPromedio;
    }

    public Double getRendimientoCombustible() {
        return rendimientoCombustible;
    }

    public void setRendimientoCombustible(Double rendimientoCombustible) {
        this.rendimientoCombustible = rendimientoCombustible;
    }

    @Override
    public String toString() {
        return "Trip{" +
                "id=" + id +
                ", vehiculo='" + vehiculo + '\'' +
                ", conductor='" + conductor + '\'' +
                ", kilometros=" + kilometros +
                ", minutos=" + minutos +
                ", combustible=" + combustible +
                ", estado='" + estado + '\'' +
                ", velocidadPromedio=" + velocidadPromedio +
                ", rendimientoCombustible=" + rendimientoCombustible +
                '}';
    }
}
