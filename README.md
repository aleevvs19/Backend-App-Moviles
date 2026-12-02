# MPAZ PRO 1.º — Backend EVA 3

## Descripción del proyecto

Este es el backend de la Evaluación 3 de Desarrollo de Aplicaciones Móviles. Lo desarrollamos con Spring Boot para que la aplicación **MPAZ PRO 1.º** guarde sus datos en una base de datos y no solo en el teléfono

El servidor maneja el inicio de sesión de los tres perfiles (Estudiante, Docente y Jefatura UTP), guarda el material educativo, controla quién puede autorizarlo y corrige las evaluaciones de los estudiantes

## Tecnologías utilizadas

- **Java 21** y **Spring Boot 4.2.0**
- **Spring Security con JWT:** para el login y para revisar el perfil del usuario en cada petición
- **Spring Data JPA:** para guardar y leer los datos sin escribir SQL
- **H2:** base de datos por defecto, se guarda en un archivo y no hay que instalar nada
- **MySQL:** base de datos opcional, se activa con un perfil
- **BCrypt:** para guardar las contraseñas cifradas
- **Maven:** para compilar y ejecutar el proyecto

## Cómo ejecutarlo

Se necesita tener Java 21 instalado. La primera vez Maven descarga las dependencias, así que hace falta internet

Dentro de la carpeta del proyecto:

```powershell
.\mvnw spring-boot:run
```

Cuando aparece `Started MpazproBackendApplication` el servidor ya está funcionando en `http://localhost:8080`. Para comprobarlo se puede abrir `http://localhost:8080/api/salud` en el navegador

### Base de datos

Por defecto usa **H2**. Los datos quedan en la carpeta `data/` y no se pierden al reiniciar

Para usar **MySQL**:

```powershell
$env:PERFIL="mysql"
$env:DB_PASSWORD="tu_clave"
.\mvnw spring-boot:run
```

La base `mpazpro` se crea sola si no existe. Se asume MySQL en el puerto 3306 con el usuario `root`

### Variables opcionales

| Variable | Para qué sirve |
|---|---|
| `PERFIL` | `h2` (por defecto) o `mysql` |
| `DB_PASSWORD` | Contraseña de MySQL |
| `JWT_SECRET` | Clave con la que se firman los tokens (si no se define, usa una de prueba) |

## Usuarios de prueba

Al iniciar por primera vez se crean tres usuarios. La contraseña de los tres es `1234`

| Perfil | Correo |
|---|---|
| Estudiante | estudiante01@mpazpro.test |
| Docente | docente01@mpazpro.test |
| Jefatura UTP | utp01@mpazpro.test |

## Recorrido del material

Cada contenido pasa por estos estados:

1. **Borrador:** lo crea el UTP y todavía no está listo
2. **En revisión:** lo crea el docente, o lo envía el UTP a revisión
3. **Autorizado** o **Rechazado:** el UTP lo aprueba, o lo rechaza escribiendo el motivo
4. **Publicado:** ya lo pueden ver los estudiantes
5. **Deshabilitado:** el UTP lo saca de publicación

Los estudiantes solo reciben los contenidos publicados, y sin la respuesta correcta

## Endpoints principales

| Método | Ruta | Para qué sirve |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión y recibir el token |
| GET | `/api/contenidos` | Listar contenidos (cambia según el perfil) |
| POST | `/api/contenidos` | Crear contenido (docente o UTP) |
| PUT | `/api/contenidos/{id}` | Editar un borrador (UTP) |
| PUT | `/api/contenidos/{id}/estado` | Aprobar, rechazar, publicar o deshabilitar (UTP) |
| POST | `/api/contenidos/{id}/responder` | Responder la evaluación (estudiante) |
| POST | `/api/contenidos/{id}/archivo` | Subir imagen o audio (docente o UTP) |
| GET | `/api/contenidos/{id}/archivo` | Descargar el archivo |
| GET | `/api/yo` | Ver quién es el usuario del token |
| GET | `/api/salud` | Comprobar que el servidor está funcionando |

Todas las rutas, menos el login y la de salud, necesitan el token en el encabezado `Authorization: Bearer ...`

## Archivos

Las imágenes y audios se guardan en la carpeta `uploads/` con un nombre aleatorio. El tamaño máximo es de 20 MB

## Estructura del proyecto

```
src/main/java/cl/duoc/mpazpro/
├── config/       seguridad, JWT y usuarios iniciales
├── controller/   los endpoints
├── dto/          objetos que viajan en las peticiones
├── model/        las tablas (Usuario, Contenido, estados y perfiles)
└── repository/   acceso a la base de datos
```

## Conexión con la app

La aplicación Android está en el repositorio **Eva3-App-Moviles**. Para probarla en el emulador, o en un teléfono conectado por cable, se usa:

```powershell
adb reverse tcp:8080 tcp:8080
```

Así la app puede llegar al servidor con `localhost:8080`

## Autor

Alejandro Salazar
