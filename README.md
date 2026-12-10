# MPAZ PRO 1.º — Backend del examen transversal

## Descripción del proyecto

Este es el backend del **examen transversal**. Lo desarrollamos con Spring Boot para que la aplicación **MPAZ PRO 1.º** guarde sus datos en una base de datos MySQL y no solo en el teléfono

El servidor maneja el inicio de sesión de los tres perfiles (Estudiante, Docente y Jefatura UTP), guarda el material educativo, controla quién puede autorizarlo, deja que el docente lo asigne a los estudiantes y corrige las evaluaciones pregunta por pregunta

## Tecnologías utilizadas

- **Java 21** y **Spring Boot 4.2.0**
- **Spring Security con JWT:** para el login y para revisar el perfil del usuario en cada petición
- **Spring Data JPA:** para guardar y leer los datos sin escribir SQL
- **MySQL:** base de datos principal
- **H2:** opción para ejecutarlo en un computador sin MySQL
- **BCrypt:** para guardar las contraseñas cifradas
- **Maven:** para compilar y ejecutar el proyecto

## Cómo ejecutarlo

Se necesita Java 21 y MySQL funcionando en el puerto 3306 con el usuario `root`. La primera vez Maven descarga las dependencias, así que hace falta internet

### Con MySQL (lo normal)

1. Crear el archivo `src/main/resources/application-local.properties` con la contraseña de MySQL:

```properties
spring.datasource.password=tu_clave
```

Ese archivo está en el `.gitignore`, así que no se sube a GitHub

2. Ejecutar dentro de la carpeta del proyecto:

```powershell
.\mvnw spring-boot:run
```

La base `mpazpro` se crea sola si no existe, junto con las tablas y los tres usuarios de prueba

### Sin MySQL (con H2)

Si el computador no tiene MySQL, se puede usar H2, que guarda los datos en un archivo dentro de `data/`:

```powershell
$env:PERFIL="h2"
.\mvnw spring-boot:run
```

Cuando aparece `Started MpazproBackendApplication` el servidor está funcionando en `http://localhost:8080`. Para comprobarlo se puede abrir `http://localhost:8080/api/salud` en el navegador

### Variables opcionales

| Variable | Para qué sirve |
|---|---|
| `PERFIL` | Por defecto usa `mysql,local`. Con `h2` cambia a H2 |
| `JWT_SECRET` | Clave con la que se firman los tokens (si no se define, usa una de prueba) |

## Usuarios de prueba

Al iniciar por primera vez se crean tres usuarios. La contraseña de los tres es `1234`

| Perfil | Correo |
|---|---|
| Estudiante | estudiante01@mpazpro.test |
| Docente | docente01@mpazpro.test |
| Jefatura UTP | utp01@mpazpro.test |

Para iniciar sesión hay que elegir el perfil que corresponde al usuario, si no el servidor rechaza el ingreso

## Recorrido del material

Cada lección pasa por estos estados:

1. **Borrador:** la crea el UTP y todavía no está lista
2. **En revisión:** la crea el docente, o el UTP la envía a revisión
3. **Autorizado** o **Rechazado:** el UTP la aprueba, o la rechaza escribiendo el motivo
4. **Publicado:** el UTP la deja publicada
5. **Deshabilitado:** el UTP la saca de publicación

Para que un estudiante la vea, además de estar publicada, **el docente tiene que asignarla** con una fecha de disponibilidad. Los estudiantes reciben las lecciones sin las respuestas correctas ni las explicaciones

Cada lección puede tener hasta 10 preguntas, con tres alternativas, la respuesta correcta y una explicación

## Endpoints principales

| Método | Ruta | Para qué sirve |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión y recibir el token |
| GET | `/api/contenidos` | Listar lecciones (cambia según el perfil) |
| POST | `/api/contenidos` | Crear una lección (docente o UTP) |
| PUT | `/api/contenidos/{id}` | Editar un borrador (UTP) |
| PUT | `/api/contenidos/{id}/estado` | Aprobar, rechazar, publicar o deshabilitar (UTP) |
| POST | `/api/contenidos/{id}/responder` | Responder una pregunta; el servidor la corrige (estudiante) |
| POST | `/api/contenidos/{id}/archivo` | Subir imagen o audio (docente o UTP) |
| GET | `/api/contenidos/{id}/archivo` | Descargar el archivo |
| GET | `/api/asignaciones` | Ver las lecciones asignadas (docente) |
| PUT | `/api/asignaciones/{contenidoId}` | Asignar una lección a los estudiantes (docente) |
| DELETE | `/api/asignaciones/{contenidoId}` | Quitar la asignación (docente) |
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
├── model/        las tablas (Usuario, Contenido, Pregunta, Asignacion, estados y perfiles)
└── repository/   acceso a la base de datos
```

## Conexión con la app

La aplicación Android está en el repositorio **Eva3-App-Moviles**. Para probarla en el emulador, o en un teléfono conectado por cable, se usa:

```powershell
adb reverse tcp:8080 tcp:8080
```

Así la app puede llegar al servidor con `localhost:8080`

## Cosas que quedaron pendientes

- La asignación guarda un máximo de intentos, pero el servidor todavía no lo usa para limitar las respuestas
- La conexión es HTTP, pensada para pruebas

## Autor

Alejandro Salazar
