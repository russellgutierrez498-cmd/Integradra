package org.example;

public class SolicitudAgendarCompleto {
    private String nombre;
    private String apellidos;
    private String celular;
    private String correo;
    private String motivo;
    private String fecha;
    private String hora;
    private String origen;
    private Integer id_doctor;

    public SolicitudAgendarCompleto() {}

    // Getters y Setters
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public Integer getId_doctor() { return id_doctor; }
    public void setId_doctor(Integer id_doctor) { this.id_doctor = id_doctor; }
}