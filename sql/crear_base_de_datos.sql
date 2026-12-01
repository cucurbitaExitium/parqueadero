-- Ejecutar en SQL Server Management Studio (SSMS) con una conexion que tenga permisos de administrador.
-- Solo hay que crear la base de datos vacia: las tablas las crea Spring Boot (Hibernate) al arrancar.

IF DB_ID('parqueadero_db') IS NULL
BEGIN
    CREATE DATABASE parqueadero_db;
END
GO

-- OPCIONAL: crear un usuario propio en vez de usar "sa".
-- Cambia la clave antes de ejecutar y luego ponla en application.properties (o en la variable DB_PASSWORD).
/*
CREATE LOGIN parqueadero_user WITH PASSWORD = 'Cambia_Esta_Clave_123!';
GO
USE parqueadero_db;
GO
CREATE USER parqueadero_user FOR LOGIN parqueadero_user;
ALTER ROLE db_owner ADD MEMBER parqueadero_user;
GO
*/

-- Consultas utiles para revisar los datos una vez la aplicacion este corriendo:
-- USE parqueadero_db;
-- SELECT * FROM espacios;
-- SELECT * FROM registros ORDER BY hora_entrada DESC;
