package com.parqueadero.model;

public class Espacio {

    private String codigo;
    private TipoVehiculo tipo;
    private boolean ocupado;

    public Espacio() {
    }

    public Espacio(String codigo, TipoVehiculo tipo) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.ocupado = false;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public TipoVehiculo getTipo() {
        return tipo;
    }

    public void setTipo(TipoVehiculo tipo) {
        this.tipo = tipo;
    }

    public boolean isOcupado() {
        return ocupado;
    }

    public void setOcupado(boolean ocupado) {
        this.ocupado = ocupado;
    }
}
