# E-commerce - Microservicios Auth, Catalogo y Notificacion

> Portada del proyecto: [README.md](README.md). Este archivo es la guía detallada para levantarlo y probarlo.

Proyecto de Profundizacion de Software, grupo 802.

## Que hay en este repositorio

```
auth/            microservicio de autenticacion   puerto 8080   base ecommerce_auth
catalogo/        microservicio de catalogo        puerto 8081   base ecommerce_catalogo
notificacion/    microservicio de notificacion    puerto 8082   sin base (SMS con Twilio y correo SMTP)
base_de_datos/   respaldo de PostgreSQL de cada base, con estructura y datos
postman/         coleccion con las peticiones listas para importar
documentacion/   explicacion del codigo y la guia de la actividad
```

## Como levantarlo en un PC nuevo

Necesitas JDK 21 y PostgreSQL 18 en `localhost:5432`. Las credenciales y secretos se leen de
variables de entorno (ver `.env.example` y la tabla del README): `DB_USER`, `DB_PASSWORD`,
`JWT_SECRET` (igual en auth y catalogo) y `SERVICE_TOKEN` (igual en los tres servicios).

**1. Restaurar las bases**

Cada microservicio es dueno de sus datos, por eso hay dos bases separadas y no hay
llave foranea entre `carrito` y `usuarios`: Catalogo pregunta por el usuario a Auth por API.

```
createdb -U postgres ecommerce_auth
psql -U postgres -d ecommerce_auth -f base_de_datos/ecommerce_auth.sql
createdb -U postgres ecommerce_catalogo
psql -U postgres -d ecommerce_catalogo -f base_de_datos/ecommerce_catalogo.sql
```

- `ecommerce_auth`: tabla usuarios.
- `ecommerce_catalogo`: tablas producto, carrito e item_carrito, con 2 llaves foraneas internas.
- El dinero (saldo, precio, subtotal, total) se guarda como `numeric(15,2)` y en Java es `BigDecimal`.

**2. Credenciales de notificacion (opcional)**

Sin credenciales todo funciona igual: la notificacion responde `RECHAZADA` con el motivo
y el registro o la compra no se afectan. Para que lleguen de verdad, definir estas variables
de entorno antes de levantar `notificacion` (en IntelliJ: Run configuration -> Environment variables).
No se escriben en el codigo para no subirlas al repositorio.

| Variable | Para que |
|---|---|
| TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, TWILIO_NUMERO_ORIGEN | SMS con Twilio |
| MAIL_USERNAME, MAIL_PASSWORD | correo (con Gmail, `MAIL_PASSWORD` es una clave de aplicacion) |
| MAIL_HOST, MAIL_PORT | solo si no es Gmail (por defecto smtp.gmail.com y 587) |

**3. Levantar los servicios, en este orden**

Notificacion y Auth primero, porque Catalogo les pregunta a los dos.

```
cd notificacion
mvnw spring-boot:run          esperar a "Tomcat started on port 8082"
```

En otra terminal:

```
cd auth
mvnw spring-boot:run          esperar a "Tomcat started on port 8080"
```

En otra terminal:

```
cd catalogo
mvnw spring-boot:run          esperar a "Tomcat started on port 8081"
```

**4. Importar la coleccion en Postman**

Import -> File -> `postman/Catalogo_Ecommerce.postman_collection.json`

Usa variables, asi que no hay que editar cada peticion:

| Variable | Valor |
|---|---|
| authUrl | http://localhost:8080/api/ecommerce/usuario |
| catalogoUrl | http://localhost:8081/api/ecommerce |
| notificacionUrl | http://localhost:8082/api/ecommerce/notificacion |
| idUsuario | 7 |
| telefono | celular que recibe los SMS |
| correo | correo que recibe las notificaciones |

## Orden para probar

1. Usuario -> Registrar usuario (llega SMS y correo de bienvenida)
   Despues Usuario -> Login: guarda el token y las demas peticiones lo envian solas.
   Recargar saldo y crear productos piden un usuario ADMIN (se asigna en la base: `update usuarios set rol = 'ADMIN' where correo = '...'`).
2. Productos -> Crear producto
3. Saldo -> Recargar saldo
4. Carrito -> Crear carrito
5. Carrito -> Agregar producto
6. Carrito -> Ver carrito (se ve el total calculado)
7. Carrito -> COMPRAR (llega SMS y correo de la compra)
8. Saldo -> Consultar saldo y Productos -> Listar, para ver el descuento

## Pruebas

```
cd auth          mvnw test
cd catalogo      mvnw test
cd notificacion  mvnw test
```

Prueban las reglas de negocio de los casos de uso: el ejemplo de la guia (2 mouse + 1 audifonos
= $170.000), los rechazos por saldo y por stock, el cobro doble y que se devuelva el dinero y el
stock si la compra falla a mitad de camino. `AuthhApplicationTests` necesita la base levantada.

## Codigos de respuesta

| Codigo | Cuando |
|---|---|
| 200 | la peticion se atendio (en catalogo y notificacion tambien los rechazos de negocio, con el motivo en el cuerpo) |
| 400 | auth: validacion de negocio rechazada, `{"error": "..."}` |
| 401 | falta el token, vencio o la firma no es valida |
| 403 | el token es valido pero no es del dueno ni de un ADMIN |
| 404 | el recurso pedido no existe |
| 409 | auth: el correo ya esta registrado |
| 429 | demasiados intentos de login |
| 500 | error no controlado (por ejemplo, Auth apagado al comprar) |

Se maneja con dos excepciones propias en cada microservicio:
`ValidacionNegocioException` y `NoEncontradoException`; en auth las traduce `ManejadorErrores`.

## Como se protege la compra

1. Se valida todo antes de tocar nada: carrito con productos, usuario, stock y saldo, con el precio actual de cada producto.
2. El carrito pasa de `ACTIVO` a `PROCESANDO` en una sola sentencia. Si llega una segunda
   compra del mismo carrito, no lo encuentra en `ACTIVO` y se rechaza: no se cobra dos veces.
3. Se descuenta el stock de todos los productos en una sola transaccion (todo o nada).
4. Auth descuenta el saldo con `update ... where saldo >= monto`, asi dos compras al tiempo no dejan el saldo negativo.
5. Si el cobro falla se devuelve el stock; si falla al guardar la compra se devuelve tambien el dinero.
   En ambos casos el carrito vuelve a `ACTIVO`.
6. El carrito queda `COMPRADO` y se notifica al usuario. Si la notificacion falla, la compra no se revierte.

## Notas

- Las contrasenas se guardan con BCrypt y nunca se devuelven al cliente.
- Al registrarse, el rol siempre es `USER` y el correo no se puede repetir.
- Al actualizar un usuario, lo que no se envia se conserva (por ejemplo la clave). El rol y el saldo no se cambian por el CRUD.
- El saldo no se puede asignar desde el CRUD: un usuario nuevo nace en 0 y solo
  cambia con las APIs de recargar y descontar.
- Agregar productos al carrito no descuenta inventario ni cobra. El stock y el
  saldo solo se mueven al confirmar la compra.
- No se puede eliminar un producto que ya esta en carritos o compras, para no dejar compras sin su producto.
