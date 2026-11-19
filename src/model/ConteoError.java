package model;

/** Cantidad de errores de un mismo motivo; reemplaza al HashMap de estadísticas. */
public class ConteoError {

    private final String motivo;
    private int cantidad;

    public ConteoError(String motivo) {
        this.motivo = motivo;
        this.cantidad = 0;
    }

    public void incrementar() {
        cantidad++;
    }

    public String getMotivo() {
        return motivo;
    }

    public int getCantidad() {
        return cantidad;
    }

    @Override
    public String toString() {
        return motivo + ": " + cantidad;
    }
}
