package model;

/** Registro de una matricula: que estudiante cursa que asignatura y en que periodo. */
public class Matricula {

    private String estudiante;
    private String asignatura;
    private String periodo;
    private String estado;

    /** Crea una matricula con sus datos ya validados. */
    public Matricula(String estudiante, String asignatura, String periodo, String estado) {
        this.estudiante = estudiante;
        this.asignatura = asignatura;
        this.periodo = periodo;
        this.estado = estado;
    }

    public String getEstudiante() {
        return estudiante;
    }

    public String getAsignatura() {
        return asignatura;
    }

    public String getPeriodo() {
        return periodo;
    }

    public String getEstado() {
        return estado;
    }

    /** Devuelve el registro en formato CSV, usado en la fase Load. */
    public String toCsv() {
        return Csv.campo(estudiante) + "," + Csv.campo(asignatura) + "," + Csv.campo(periodo) + "," + Csv.campo(estado);
    }

    @Override
    public String toString() {
        return estudiante + " -> " + asignatura + " | " + periodo + " | " + estado;
    }
}
