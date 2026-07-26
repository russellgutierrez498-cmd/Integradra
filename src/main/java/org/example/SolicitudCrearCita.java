package org.example;

public class SolicitudCrearCita {
    private Integer id_paciente;
    private Integer id_doctor;
    private String fecha;
    private String hora;
    private String motivo;

    public SolicitudCrearCita() {}

    public Integer getId_paciente() { return id_paciente; }
    public void setId_paciente(Integer id_paciente) { this.id_paciente = id_paciente; }

    public Integer getId_doctor() { return id_doctor; }
    public void setId_doctor(Integer id_doctor) { this.id_doctor = id_doctor; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getHora() { return hora; }
    public void setHora(String hora) { this.hora = hora; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    
}