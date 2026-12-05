package com.bellaimagen;

import com.bellaimagen.dao.*;
import com.bellaimagen.modelo.*;
import com.bellaimagen.conexion.FabricaConexion;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.mindrot.jbcrypt.BCrypt;

/** Pruebas de lógica y persistencia DAO en H2; no son pruebas de interfaz JavaFX. */
class VerificacionE3Test {
    FabricaConexion db;
    CitaDAO citas;
    PermutaDAO permutas;
    final LocalDate dia = LocalDate.of(2030, 1, 15);
    @BeforeEach void preparar() throws Exception {
        String url="jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1";
        db=()->DriverManager.getConnection(url,"sa","");
        citas=new CitaDAO(db); permutas=new PermutaDAO(db);
        sql("CREATE TABLE CLIENTE(id_cliente INT PRIMARY KEY, nombre VARCHAR(100))");
        sql("CREATE TABLE ESPECIALISTA(id_especialista INT PRIMARY KEY, nombre VARCHAR(100),especialidad VARCHAR(100),estado VARCHAR(20))");
        sql("CREATE TABLE SERVICIO(id_servicio INT PRIMARY KEY,nombre VARCHAR(100))");
        sql("CREATE TABLE CITA(id_cita INT AUTO_INCREMENT PRIMARY KEY,fecha_hora_inicio TIMESTAMP,fecha_hora_fin TIMESTAMP,estado VARCHAR(30),id_cliente INT,id_especialista INT)");
        sql("CREATE TABLE DETALLE_CITA(id_detalle INT AUTO_INCREMENT PRIMARY KEY,id_cita INT,id_servicio INT,precio_aplicado DECIMAL(10,2))");
        sql("CREATE TABLE PERMUTA_TURNO(id_permuta INT AUTO_INCREMENT PRIMARY KEY,fecha DATE,id_especialista_origen INT,id_especialista_destino INT,estado VARCHAR(30))");
        sql("CREATE TABLE USUARIO(id_usuario INT AUTO_INCREMENT PRIMARY KEY,nombre VARCHAR(100),usuario VARCHAR(50),contrasena_hash VARCHAR(255),rol VARCHAR(30),estado VARCHAR(20))");
        sql("INSERT INTO CLIENTE VALUES(1,'Cliente ficticio')");
        sql("INSERT INTO ESPECIALISTA VALUES(1,'Laura ficticia','Uñas','Activo'),(2,'Camila ficticia','Maquillaje','Activo'),(3,'Ana ficticia',' uñas ','Activo')");
        sql("INSERT INTO SERVICIO VALUES(1,'Manicure'),(2,'Pedicure')");
    }
    void sql(String text) throws Exception {try(Connection c=db.abrir();Statement s=c.createStatement()){s.execute(text);}}
    int numero(String text) throws Exception {try(Connection c=db.abrir();Statement s=c.createStatement();ResultSet r=s.executeQuery(text)){r.next();return r.getInt(1);}}
    Servicio manicure(){return new Servicio(1,"Manicure",60,15,150);}
    Servicio pedicure(){return new Servicio(2,"Pedicure",60,15,180);}
    Cita cita(int hora,int minuto){return new Cita(dia.atTime(hora,minuto),1,1,List.of(manicure()));}
    Permuta permuta(int destino){Permuta p=new Permuta();p.setFecha(dia);p.setIdEspecialistaOrigen(1);p.setIdEspecialistaDestino(destino);return p;}
    @Test void re01_cancelarPersisteYLiberaHorario() throws Exception {
        Cita c=cita(10,0);int id=citas.registrar(c);
        assertTrue(citas.actualizarEstado(id,"Cancelada"));
        assertEquals(1,numero("SELECT COUNT(*) FROM CITA WHERE estado='Cancelada'"));
        assertFalse(citas.hayConflicto(1,dia.atTime(10,0),dia.atTime(11,15)));
        assertTrue(citas.registrar(cita(10,0))>0);
    }
    @Test void re02_recepcionistaActivaAutenticaYEsAdmitida() throws Exception {
        Usuario u=new Usuario();u.setNombre("Personal ficticio");u.setUsuario("recep_prueba");u.setContrasena("PruebaSoloLocal-2030");u.setRol("RECEPCIONISTA");
        UsuarioDAO dao=new UsuarioDAO(db);assertTrue(dao.registrar(u));
        Usuario a=dao.autenticar("recep_prueba","PruebaSoloLocal-2030");
        assertNotNull(a);assertTrue(AccesoPersonal.puedeEntrar(a.getRol()));
        assertFalse(AccesoPersonal.administraCatalogos(a.getRol()));
    }
    @Test void re03_permutaIncompatibleRechazadaSinInsertar() throws Exception {
        citas.registrar(cita(10,0));
        assertThrows(SQLException.class,()->permutas.insertar(permuta(2)));
        assertEquals(0,numero("SELECT COUNT(*) FROM PERMUTA_TURNO"));
    }
    @Test void re04_textosUtf8SinMojibake() throws Exception {
        String s=Files.readString(Path.of("src/main/java/com/bellaimagen/PanelAdministrativo.java"));
        assertTrue(s.contains("¡Bienvenido a Bella Imagen!"));
        assertTrue(s.contains("Administración de citas"));assertTrue(s.contains("¿Qué deseas hacer?"));
        assertFalse(s.contains("Ã"));assertFalse(s.contains("Â"));
    }
    @Test void rg01_dosServiciosConBufferDan150Minutos(){
        assertEquals(150,citas.calcularDuracionTotal(List.of(manicure(),pedicure())));
        assertEquals(dia.atTime(12,30),citas.calcularFechaHoraFin(dia.atTime(10,0),List.of(manicure(),pedicure())));
    }
    @Test void rg02_solapeRechazadoPeroHoraLimiteAceptada() throws Exception {
        citas.registrar(new Cita(dia.atTime(10,0),1,1,List.of(manicure(),pedicure())));
        assertThrows(SQLException.class,()->citas.registrar(cita(11,0)));
        Cita siguiente=cita(12,30);assertTrue(citas.registrar(siguiente)>0);
        assertEquals(dia.atTime(13,45),siguiente.getFechaHoraFin());
        assertEquals(2,numero("SELECT COUNT(*) FROM CITA"));
    }
    @Test void rg03_permutaCompatibleSeRegistra() throws Exception {
        citas.registrar(cita(10,0));permutas.insertar(permuta(3));
        assertEquals(1,numero("SELECT COUNT(*) FROM PERMUTA_TURNO WHERE estado='Pendiente'"));
    }
    @Test void rg04_claveIncorrectaEInactivoNoAutentican() throws Exception {
        Usuario u=new Usuario();u.setNombre("Ficticio");u.setUsuario("admin_prueba");u.setContrasena("PruebaSoloLocal-2030");u.setRol("ADMINISTRADOR");
        UsuarioDAO d=new UsuarioDAO(db);d.registrar(u);
        assertNull(d.autenticar("admin_prueba","incorrecta"));
        sql("UPDATE USUARIO SET estado='Inactivo'");
        assertNull(d.autenticar("admin_prueba","PruebaSoloLocal-2030"));
    }
    @Test void rg05_rolesDesconocidosNoEntran(){assertFalse(AccesoPersonal.puedeEntrar(null));assertFalse(AccesoPersonal.puedeEntrar("OTRO"));assertTrue(AccesoPersonal.administraCatalogos("ADMINISTRADOR"));}
    @Test void rg06_sinServiciosNoInserta() throws Exception {
        assertThrows(SQLException.class,()->citas.registrar(new Cita(dia.atTime(10,0),1,1,List.of())));
        assertEquals(0,numero("SELECT COUNT(*) FROM CITA"));
    }
    @Test void rg07_permutaMismoEspecialistaNoInserta() throws Exception {assertThrows(SQLException.class,()->permutas.insertar(permuta(1)));assertEquals(0,numero("SELECT COUNT(*) FROM PERMUTA_TURNO"));}
    @Test void rg08_noReactivarCanceladaSobreOtroTurno() throws Exception {
        int id=citas.registrar(cita(10,0));citas.actualizarEstado(id,"Cancelada");citas.registrar(cita(10,0));
        assertThrows(SQLException.class,()->citas.actualizarEstado(id,"Programada"));
        assertEquals(1,numero("SELECT COUNT(*) FROM CITA WHERE estado='Cancelada'"));
    }
    @Test void rg09_estadoInvalidoNoModifica() throws Exception {
        int id=citas.registrar(cita(10,0));assertThrows(IllegalArgumentException.class,()->citas.actualizarEstado(id,"Desconocido"));
        assertEquals(1,numero("SELECT COUNT(*) FROM CITA WHERE estado='Programada'"));
    }
}
