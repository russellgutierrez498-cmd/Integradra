package org.example;

public class SolicitudCita {
    private String promocion;
    private String nombre;
    private String telefono;
    private String fecha;
    private String hora;
    private String doctor;

    // Constructor vacío
    public SolicitudCita() {}

    // Getters y Setters
    public String getPromocion() { return promocion; }
    public void setPromocion(String promocion) { this.promocion = promocion; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getDoctor() { return doctor; }
    public void setDoctor(String doctor) { this.doctor = doctor; }
}