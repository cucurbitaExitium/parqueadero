# Resumen del proyecto: Parqueadero

## 1. Proyecto inicial

El proyecto comenzó como una aplicación web de parqueadero desarrollada con:

- Spring Boot
- Java 25
- Maven
- Spring Data JPA
- SQL Server
- HTML, CSS y JavaScript
- Bootstrap

Incluía funcionalidades para:

- Registrar vehículos dentro del parqueadero.
- Asignar espacios libres.
- Registrar entradas y salidas.
- Calcular cobros por hora o fracción.
- Consultar vehículos activos, historial y espacios.
- Mostrar ingresos del día.
- Administrar cuentas de usuario.

## 2. Instalación local

Se preparó el entorno de Windows y se verificó que Java y Maven no estaban instalados inicialmente.

Se realizó lo siguiente:

- Instalación de Microsoft OpenJDK 25.
- Configuración de `JAVA_HOME`.
- Descarga e instalación portátil de Apache Maven 3.9.11.
- Verificación de Java y Maven.
- Inicio del proyecto con Maven.

Para probar sin SQL Server se utilizó el perfil H2:

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

La aplicación local quedó disponible en:

```text
http://localhost:8080
```

## 3. Migración de SQL Server a Firebase

El proyecto se adaptó para utilizar Firebase y Cloud Firestore en lugar de SQL Server y JPA.

Se realizó:

- Eliminación de las dependencias SQL/JPA del proyecto Maven.
- Incorporación de `firebase-admin`.
- Conversión de los modelos JPA a clases compatibles con Firestore.
- Creación de repositorios para:
  - Espacios.
  - Registros de vehículos.
  - Cuentas de usuario.
- Configuración de Firebase mediante Project ID y credenciales de cuenta de servicio.
- Configuración de colecciones:
  - `espacios`.
  - `registros`.
  - `cuentas`.
- Inicialización automática de 20 espacios de carro y 10 espacios de moto.
- Creación automática de la cuenta administradora.

## 4. Preparación del repositorio Git

Se creó el repositorio local con Git y se configuró el remoto:

```text
https://github.com/cucurbitaExitium/parqueadero.git
```

Se corrigieron problemas encontrados durante la preparación:

- Identidad Git configurada con el usuario correcto.
- Eliminación de una carpeta `src` añadida accidentalmente como repositorio Git interno.
- Inclusión correcta de todo el código fuente.
- Creación de commits para el proyecto y la migración a Firebase.
- Subida de la rama `main` al repositorio GitHub.

El estado Git quedó preparado para seguir recibiendo cambios en `main`.

## 5. Intento inicial de despliegue en Vercel

Inicialmente se intentó desplegar el proyecto Spring Boot directamente en Vercel.

Esto no fue correcto porque Vercel no ejecuta directamente Spring Boot/Tomcat. Se obtuvo un resultado de página inexistente o 404.

La solución fue crear una versión compatible con Vercel basada en:

- Archivos estáticos para el frontend.
- Funciones serverless de Node.js para el backend.
- Firebase Admin SDK para operar Firestore.

## 6. Adaptación para Vercel

Se agregaron los siguientes elementos:

- `package.json` con la dependencia `firebase-admin`.
- `package-lock.json`.
- Carpeta `public/` para el frontend.
- Carpeta `api/` para el backend serverless.
- Archivo `api/index.js` con las operaciones REST.
- Archivo `vercel.json` para las rutas y el directorio público.

Se implementaron las operaciones de:

- Inicio y cierre de sesión.
- Registro de cuentas.
- Creación de usuarios por administradores.
- Registro de entradas.
- Registro de salidas.
- Consulta de vehículos activos.
- Consulta del historial.
- Consulta de espacios.
- Consulta del resumen e ingresos.
- Eliminación del historial.

## 7. Configuración de Firebase para Vercel

En Vercel se configuraron las variables de entorno de Production:

- `FIREBASE_PROJECT_ID`
- `FIREBASE_CLIENT_EMAIL`
- `FIREBASE_PRIVATE_KEY`
- `SESSION_SECRET`
- `ADMIN_PASSWORD`
- `ADMIN_EMAIL`
- `PARQUEADERO_TARIFA_CARRO`
- `PARQUEADERO_TARIFA_MOTO`

Los valores privados se almacenaron como secretos de Vercel y no se incluyeron en el repositorio público.

Se verificó que la API entregara:

- 20 espacios de carro.
- 10 espacios de moto.
- 0 vehículos ocupados inicialmente.
- Tarifa de 4000 COP para carros.
- Tarifa de 2000 COP para motos.

## 8. Configuración de Git y rama Production

El proyecto quedó conectado en Vercel al repositorio:

```text
cucurbitaExitium/parqueadero
```

La rama utilizada para Production fue:

```text
main
```

Se realizó el despliegue desde la terminal mediante Vercel CLI y después se realizaron nuevos despliegues usando el último commit.

## 9. Corrección de Deployment Protection

Los primeros dominios nuevos mostraban una pantalla de inicio de sesión de Vercel. La causa fue **Vercel Authentication/SSO**, no un problema de Firebase.

Se desactivó la protección SSO del proyecto `parqueadero` mediante:

```powershell
vercel project protection disable parqueadero --sso -y
```

Esto permitió que visitantes externos pudieran abrir la aplicación sin iniciar sesión en Vercel.

## 10. Resultado final

El despliegue público quedó disponible en:

```text
https://parqueadero-seven.vercel.app
```

Se comprobó que:

- La página principal carga correctamente.
- La pantalla de inicio de sesión aparece dentro de la aplicación.
- El endpoint `/api/parqueadero/resumen` devuelve datos desde Firestore.
- Los espacios iniciales se crean correctamente.
- Firebase responde mediante el backend serverless.

## 11. Recomendaciones de seguridad

Se deben tener las siguientes precauciones:

- Rotar inmediatamente la clave privada de Firebase que haya sido mostrada o compartida.
- Eliminar del entorno local cualquier archivo JSON que ya no sea necesario.
- No subir credenciales privadas al repositorio GitHub.
- Cambiar la contraseña inicial `1234567` por una contraseña segura en la variable `ADMIN_PASSWORD`.
- Cambiar `SESSION_SECRET` por una cadena larga, aleatoria y privada.
- Configurar reglas de seguridad adicionales en Firestore si la aplicación será utilizada públicamente.
- Revisar los registros de Vercel si aparece cualquier error después de modificaciones futuras.

## 12. Comandos principales

Ejecutar la aplicación local con H2:

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Publicar cambios a GitHub:

```powershell
git add -A
git commit -m "Descripción del cambio"
git push origin main
```

Crear un despliegue de Vercel desde la terminal:

```powershell
vercel --prod --yes
```

Consultar las variables de Vercel:

```powershell
vercel env ls
```

Desactivar autenticación obligatoria de Vercel:

```powershell
vercel project protection disable parqueadero --sso -y
```
