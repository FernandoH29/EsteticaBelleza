package com.bellaimagen.conexion;
import java.sql.Connection;
import java.sql.SQLException;
/** Permite pruebas aisladas; la aplicación conserva Conexion.conectar(). */
@FunctionalInterface
public interface FabricaConexion {
    Connection abrir() throws SQLException;
}
