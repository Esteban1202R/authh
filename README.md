# authh: e-commerce en microservicios con Spring Boot

API de un e-commerce dividida en tres microservicios (autenticación, catálogo con carrito y notificaciones), con arquitectura hexagonal, PostgreSQL y una **evaluación de seguridad propia basada en OWASP Top 10:2025**.

Proyecto de la asignatura Profundización de Software (grupo 802), Ingeniería de Sistemas y Computación, Universidad de Cundinamarca.

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-336791)

## Arquitectura

```mermaid
flowchart LR
    C[Cliente / Postman]
    subgraph Servicios
        A["auth :8080<br/>usuarios, login, saldo"]
        K["catalogo :8081<br/>productos, carrito, compra"]
        N["notificacion :8082<br/>SMS y correo"]
    end
    DA[(ecommerce_auth)]
    DK[(ecommerce_catalogo)]
    T[Twilio]
    S[SMTP]

    C --> A
    C --> K
    K -- "consulta usuario,<br/>descuenta saldo" --> A
    A -- "bienvenida" --> N
    K -- "confirmación de compra" --> N
    A --- DA
    K --- DK
    N --> T
    N --> S
```

- **Una base por microservicio.** No hay llave foránea entre `carrito` y `usuarios`: catálogo le pregunta a auth por API (REST con `RestTemplate` y tiempos límite).
- **Arquitectura hexagonal en cada servicio.** El dominio (modelos, casos de uso y puertos o *gateways*) no depende de Spring ni de JPA; la infraestructura implementa los puertos.

```
com.ecommerce.<servicio>/
├─ application/       configuración: crea los casos de uso como @Bean
├─ domain/
│   ├─ model/         entidades y gateways (interfaces)
│   ├─ usecase/       reglas de negocio
│   └─ exception/
└─ infraestructure/
    ├─ driver_adapters/   JPA, clientes REST, Twilio, SMTP
    ├─ entry_points/      controladores REST y DTOs
    └─ mapper/
```

## Tecnologías

Java 21 · Spring Boot 4.1.1 · Spring Data JPA · PostgreSQL 18 · BCrypt (spring-security-crypto) · OpenFeign (Twilio) · Spring Mail · Lombok · JUnit 5 + Mockito · Postman

## Cómo correrlo

Requisitos: JDK 21 y PostgreSQL en `localhost:5432`.

1. **Restaurar las bases:**
   ```bash
   createdb -U postgres ecommerce_auth
   psql -U postgres -d ecommerce_auth -f base_de_datos/ecommerce_auth.sql
   createdb -U postgres ecommerce_catalogo
   psql -U postgres -d ecommerce_catalogo -f base_de_datos/ecommerce_catalogo.sql
   ```
2. **Configurar credenciales.** Ajusta el usuario y la clave de PostgreSQL en los `application.properties` de `auth` y `catalogo`. Twilio y el correo se leen de variables de entorno (`TWILIO_*`, `MAIL_*`) y son opcionales: sin ellas, la notificación responde `RECHAZADA` y el resto funciona igual.
3. **Levantar los servicios en este orden:**
   ```bash
   cd notificacion && ./mvnw spring-boot:run   # puerto 8082
   cd auth && ./mvnw spring-boot:run           # puerto 8080
   cd catalogo && ./mvnw spring-boot:run       # puerto 8081
   ```
4. **Probar con Postman:** importa `postman/Catalogo_Ecommerce.postman_collection.json`.

La guía paso a paso (orden de prueba, variables de Postman, reglas de la compra) está en [LEEME.md](LEEME.md).

## Endpoints principales

| Servicio | Método y ruta | Qué hace |
|---|---|---|
| auth | `POST /api/ecommerce/usuario/save` | registro (rol `USER`, saldo 0) |
| auth | `POST /api/ecommerce/usuario/login` | inicio de sesión |
| auth | `GET /api/ecommerce/usuario/{id}` | consultar usuario |
| auth | `PUT /api/ecommerce/usuario/saldo/recargar/{id}/{monto}` | recargar saldo |
| catalogo | `POST /api/ecommerce/producto/save` | crear producto |
| catalogo | `POST /api/ecommerce/carrito/agregar/{idUsuario}/{idProducto}/{cantidad}` | agregar al carrito |
| catalogo | `POST /api/ecommerce/carrito/comprar/{idUsuario}` | confirmar compra |
| notificacion | `POST /api/ecommerce/notificacion/enviar` | enviar SMS o correo |

## Seguridad

Lo que el diseño ya hace bien:

- **Contraseñas con BCrypt** (`EncrypterGatewayImpl`). `UsuarioResponse` nunca devuelve la clave.
- **Login con mensaje genérico** ("Credenciales incorrectas"): no revela si el correo existe.
- **El rol lo asigna el servidor:** todo registro nace como `USER`, aunque el JSON mande otro rol.
- **El saldo no se asigna desde el CRUD:** nace en 0 y solo cambia con recargar o descontar. Rechaza montos ≤ 0 o con más de dos decimales.
- **Dinero en `BigDecimal`** y `numeric(15,2)`. El descuento es atómico (`update ... where saldo >= monto`), así que dos compras simultáneas no dejan saldo negativo, y no se cobra dos veces el mismo carrito.
- **Secretos de Twilio y SMTP por variables de entorno**, fuera del repositorio.

Además, la API tiene una **evaluación de vulnerabilidades propia** con OWASP Top 10:2025: hallazgos con puntaje CVSS 3.1, pasos para reproducirlos y un plan de remediación. Está en [`docs/seguridad/EVALUACION_SEGURIDAD.md`](docs/seguridad/EVALUACION_SEGURIDAD.md).

## Pruebas

```bash
cd auth && ./mvnw test
cd catalogo && ./mvnw test
cd notificacion && ./mvnw test
```

Prueban las reglas de negocio de cada caso de uso: rechazos por saldo y stock, cobro doble y reversión si la compra falla a mitad de camino. `AuthhApplicationTests` necesita la base de datos levantada.

## Autor

**Ian Esteban Ruiz Posso**, estudiante de Ingeniería de Sistemas y Computación (Universidad de Cundinamarca).
[GitHub](https://github.com/Esteban1202R) · [LinkedIn](https://www.linkedin.com/in/esteban-ruiz-825676205/)

## Cómo se hizo

Ian desarrolló los microservicios para la asignatura. La documentación, la evaluación de seguridad y las correcciones se hicieron con asistencia de IA (Claude Code), bajo su dirección y revisión.
