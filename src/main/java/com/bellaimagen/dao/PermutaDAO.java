package com.bellaimagen.dao;

import com.bellaimagen.conexion.Conexion;
import com.bellaimagen.conexion.FabricaConexion;
import com.bellaimagen.modelo.Permuta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class PermutaDAO {

    private final FabricaConexion conexiones;
    public PermutaDAO() { this(Conexion::conectar); }
    public PermutaDAO(FabricaConexion conexiones) {
        this.conexiones = java.util.Objects.requireNonNull(conexiones);
    }

    public void insertar(Permuta permuta) throws SQLException {

        if (permuta.getFecha() == null) {
            throw new SQLException("Debes seleccionar una fecha.");
        }

        if (permuta.getIdEspecialistaOrigen()
                == permuta.getIdEspecialistaDestino()) {
            throw new SQLException(
                    "Los especialistas deben ser diferentes.");
        }

        String sql = """
                INSERT INTO PERMUTA_TURNO
                (fecha, id_especialista_origen,
                 id_especialista_destino, estado)
                VALUES (?, ?, ?, 'Pendiente')
                """;

        try (Connection conexion = conexiones.abrir()) {
            validarCobertura(conexion, permuta);
            try (PreparedStatement ps = conexion.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(permuta.getFecha()));
                ps.setInt(2, permuta.getIdEspecialistaOrigen());
                ps.setInt(3, permuta.getIdEspecialistaDestino());
                ps.executeUpdate();
            }
        }
    }

    private static String especialidad(String texto) {
        if (texto == null) return "";
        return java.text.Normalizer.normalize(texto.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(java.util.Locale.ROOT);
    }

    private void validarCobertura(Connection con, Permuta permuta) throws SQLException {
        java.util.Map<Integer, String> tipos = new java.util.HashMap<>();
        String consulta = "SELECT id_especialista, especialidad FROM ESPECIALISTA "
                + "WHERE id_especialista IN (?, ?) AND estado = 'Activo'";
        try (PreparedStatement ps = con.prepareStatement(consulta)) {
            ps.setInt(1, permuta.getIdEspecialistaOrigen());
            ps.setInt(2, permuta.getIdEspecialistaDestino());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) tipos.put(rs.getInt(1), especialidad(rs.getString(2)));
            }
        }
        if (tipos.size() != 2) throw new SQLException("Ambos especialistas deben existir y estar activos.");
        String citas = "SELECT COUNT(*) FROM CITA WHERE id_especialista = ? "
                + "AND estado IN ('Programada', 'En Atención') "
                + "AND fecha_hora_inicio < ? AND fecha_hora_fin > ?";
        try (PreparedStatement ps = con.prepareStatement(citas)) {
            ps.setInt(1, permuta.getIdEspecialistaOrigen());
            ps.setTimestamp(2, java.sql.Timestamp.valueOf(permuta.getFecha().plusDays(1).atStartOfDay()));
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(permuta.getFecha().atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                String origen = tipos.get(permuta.getIdEspecialistaOrigen());
                String destino = tipos.get(permuta.getIdEspecialistaDestino());
                if (rs.getInt(1) > 0 && (origen.isEmpty() || !origen.equals(destino))) {
                    throw new SQLException("El especialista destino no puede cubrir los servicios agendados: especialidad incompatible.");
                }
            }
        }
    }

    public List<Permuta> listarTodas() throws SQLException {

        List<Permuta> lista = new ArrayList<>();

        String sql = """
                SELECT
                    p.id_permuta,
                    p.fecha,
                    p.id_especialista_origen,
                    p.id_especialista_destino,
                    p.estado,
                    eo.nombre AS nombre_origen,
                    ed.nombre AS nombre_destino
                FROM PERMUTA_TURNO p
                INNER JOIN ESPECIALISTA eo
                    ON p.id_especialista_origen = eo.id_especialista
                INNER JOIN ESPECIALISTA ed
                    ON p.id_especialista_destino = ed.id_especialista
                ORDER BY p.fecha DESC, p.id_permuta DESC
                """;

        try (Connection conexion = conexiones.abrir();
             PreparedStatement ps = conexion.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Permuta permuta = new Permuta();

                permuta.setIdPermuta(rs.getInt("id_permuta"));
                permuta.setFecha(rs.getDate("fecha").toLocalDate());
                permuta.setIdEspecialistaOrigen(
                        rs.getInt("id_especialista_origen"));
                permuta.setIdEspecialistaDestino(
                        rs.getInt("id_especialista_destino"));
                permuta.setEstado(rs.getString("estado"));
                permuta.setNombreOrigen(rs.getString("nombre_origen"));
                permuta.setNombreDestino(rs.getString("nombre_destino"));

                lista.add(permuta);
            }
        }

        return lista;
    }

    public void actualizarEstado(int idPermuta, String nuevoEstado)
            throws SQLException {

        if (!nuevoEstado.equals("Pendiente")
                && !nuevoEstado.equals("Aprobada")
                && !nuevoEstado.equals("Rechazada")) {
            throw new SQLException("Estado de permuta no válido.");
        }

        String sql = """
                UPDATE PERMUTA_TURNO
                SET estado = ?
                WHERE id_permuta = ?
                """;

        try (Connection conexion = conexiones.abrir();
             PreparedStatement ps = conexion.prepareStatement(sql)) {

            ps.setString(1, nuevoEstado);
            ps.setInt(2, idPermuta);

            ps.executeUpdate();
        }
    }
}
