package com.parqueadero.model;

public class Cuenta {

    private String id;
    private String usuario;
    private String clave;
    private String correo;
    private Rol rol;

    protected Cuenta() {
    }

    public Cuenta(String usuario, String clave, String correo, Rol rol) {
        this.usuario = usuario;
        this.clave = clave;
        this.correo = correo;
        this.rol = rol;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getClave() {
        return clave;
    }

    public String getCorreo() {
        return correo;
    }

    public Rol getRol() {
        return rol;
    }
}
