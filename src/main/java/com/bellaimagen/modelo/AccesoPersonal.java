package com.bellaimagen.modelo;
/** Política explícita del cliente de escritorio; no sustituye permisos de MySQL. */
public final class AccesoPersonal {
    private AccesoPersonal() {}
    public static boolean puedeEntrar(String rol) {
        return "ADMINISTRADOR".equals(rol) || "RECEPCIONISTA".equals(rol);
    }
    public static boolean administraCatalogos(String rol) {
        return "ADMINISTRADOR".equals(rol);
    }
}
