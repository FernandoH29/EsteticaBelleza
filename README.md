# Bella Imagen - Sistema de Gestión para Estética

## Descripción

Bella Imagen es un sistema de gestión para un establecimiento de estética y belleza. Permite administrar clientes, especialistas, servicios, citas y permutas de turnos, además de gestionar el acceso del personal mediante usuarios y roles.

## Tecnologías utilizadas

- Java JDK 25
- JavaFX 25
- MySQL 8.0
- Maven
- JDBC (MySQL Connector/J)
- BCrypt para el manejo seguro de contraseñas
- Dotenv para la configuración de variables de entorno
- Git y GitHub

## Requisitos previos

Antes de ejecutar el proyecto se necesita instalar:

1. JDK 25.
2. Apache Maven 3.9.11 (versión verificada en U4-E3).
3. MySQL 8.0 o una base de datos MySQL compatible accesible desde la nube.
4. Visual Studio Code.
5. Git.

## Descargar el proyecto

Clonar el repositorio:

```bash
git clone https://github.com/FernandoH29/EsteticaBelleza.git
```

Entrar en la carpeta:

```bash
cd EsteticaBelleza
```

Abrir el proyecto en Visual Studio Code:

```bash
code .
```

## Configuración de la base de datos

El proyecto utiliza MySQL.

La estructura de la base de datos se encuentra en:

`database/bella_imagen.sql`

Para crear una base de datos nueva, primero ejecutar en MySQL:

```sql
CREATE DATABASE bella_imagen
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;

USE bella_imagen;
```

Después ejecutar el archivo `database/bella_imagen.sql` desde MySQL Workbench.

Este archivo crea las siete tablas del sistema y sus relaciones.

## Configuración de conexión

El proyecto utiliza un archivo `.env` para almacenar los datos de conexión.

Copiar el archivo de ejemplo:

```bash
copy .env.example .env
```

Completar el archivo `.env` con los datos de conexión de MySQL:

```properties
DB_HOST=HOST_DE_MYSQL
DB_PORT=PUERTO
DB_NAME=NOMBRE_BASE_DATOS
DB_USER=USUARIO
DB_PASSWORD=CONTRASEÑA
```

**Importante:** El archivo `.env` contiene información privada y no debe subirse a GitHub.

Para utilizar la base de datos compartida de Railway, el administrador del proyecto debe proporcionar las credenciales de conexión de forma privada.

## Ejecutar el proyecto

Desde la carpeta principal ejecutar:

```bash
mvn clean javafx:run
```

Maven descargará las dependencias necesarias y ejecutará la aplicación.

## Estructura del proyecto

```text
EsteticaBelleza/
│
├── database/
│   └── bella_imagen.sql
│
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── bellaimagen/
│                   ├── conexion/
│                   ├── dao/
│                   ├── modelo/
│                   ├── vista/
│                   ├── Main.java
│                   ├── LoginView.java
│                   └── PanelAdministrativo.java
│
├── .env.example
├── .gitignore
├── pom.xml
└── README.md
```

## Seguridad

- Las contraseñas de los usuarios se almacenan mediante BCrypt.
- Las credenciales de MySQL se configuran mediante variables de entorno.
- El archivo `.env` está excluido del repositorio mediante `.gitignore`.

## Funcionalidades principales

- Inicio de sesión para el personal.
- Administración de clientes.
- Administración de especialistas.
- Administración de servicios.
- Gestión de citas.
- Agendamiento público de citas.
- Gestión de permutas de turnos.
- Control de usuarios y roles.

## Repositorio

GitHub: https://github.com/FernandoH29/EsteticaBelleza
## Verificación U4-E3

Ejecutar `mvn test` con JDK 25. Las 13 pruebas usan H2 2.3.232 en modo MySQL y datos ficticios; no requieren `.env`, no se conectan a Railway y no ejecutan ventanas JavaFX. La compilación incluye todo el código JavaFX. El éxito de estas pruebas no certifica MySQL 8, concurrencia ni interacción visual.

Cambios: estado Cancelada en agenda/DAO; acceso de Recepcionista (Inicio, Clientes y Citas; catálogos y aprobación de permutas reservados a administración); rechazo de permutas con citas activas si las especialidades no coinciden; reparación de textos UTF-8. No se agrega un estado a MySQL: CITA.estado ya es VARCHAR sin restricción ENUM.

La cobertura de permutas usa la especialidad textual normalizada, porque el esquema no tiene una relación servicio-especialista. No realiza el traslado de citas al aprobar solicitudes: ese comportamiento no se ha validado ni agregado. La política de roles del cliente no sustituye autorizaciones del servidor/base de datos.

En evidencias-u4-e3/ se conservan logs y XML antes/después. Para el antes se instrumentó el código base únicamente con la fábrica de conexiones y las dependencias de pruebas; se ejecutaron cinco pruebas seleccionadas (cancelación, incompatibilidad, textos, duración y solapes). Las tres primeras fallaron y las dos regresiones pasaron. La prueba de acceso de Recepcionista se ejecutó solo después; antes se diagnosticó la condición restrictiva en LoginView.
