# Evaluación de vulnerabilidades: authh (e-commerce en microservicios)

| Dato | Valor |
|---|---|
| Sistema evaluado | Microservicios `auth` (8080), `catalogo` (8081) y `notificacion` (8082) |
| Versión evaluada | commit `7e7ccfe` de la rama `main` |
| Entorno | Local (`localhost`), bases PostgreSQL propias. No se probó ningún sistema de terceros. |
| Fecha | Diciembre de 2026 |
| Evaluador | Ian Esteban Ruiz Posso |
| Correcciones | rama `security/hardening` (ver sección 6) |
| Referencias | OWASP Top 10:2025, OWASP API Security Top 10:2023, CVSS v3.1 |

---

## 1. Resumen ejecutivo

La tienda en línea protege bien las contraseñas y el dinero dentro de cada operación: las claves se guardan cifradas con BCrypt, el saldo no se puede inventar desde un formulario y dos compras al mismo tiempo no dejan saldos negativos.

**El problema principal es que la API no comprueba quién hace cada petición.** El inicio de sesión valida la clave, pero no entrega ninguna credencial (token o sesión) que las demás operaciones puedan verificar. En la práctica, cualquier persona que conozca las direcciones de la API puede:

- ver los datos personales de todos los clientes (correo, celular, edad y saldo) y **cambiar la contraseña de cualquiera**;
- **recargarse saldo gratis** o descontárselo a otra persona;
- **comprar con el saldo de otro cliente**;
- cambiar precios o borrar productos;
- usar el sistema para **enviar SMS y correos a cualquier destinatario**, a costa de la cuenta de Twilio y del correo de la empresa.

| Severidad | Cantidad |
|---|---|
| Crítica | 1 |
| Alta | 4 |
| Media | 3 |
| Baja | 1 |
| Informativa | 2 |

**Recomendación principal:** agregar autenticación con token (JWT) y verificar en cada operación que quien la pide sea el dueño del recurso o un administrador. Con esa sola medida se cierran los cinco hallazgos más graves. El plan detallado está en la sección 5.

---

## 2. Alcance y metodología

**Alcance:** código fuente de los tres microservicios y su configuración, y la API REST corriendo en `localhost`. Quedan fuera la infraestructura, el despliegue y los servicios de Twilio y SMTP.

**Metodología.** Se siguió el ciclo **Identificar → Proteger → Asegurar → Reportar**:

1. **Identificar:**
   - inventario de endpoints (20 rutas en total);
   - revisión manual del código con OWASP Top 10:2025 como guía (control de acceso, autenticación, configuración, manejo de errores);
   - revisión de los archivos de configuración y del historial de git en busca de secretos.
2. **Proteger:** para cada hallazgo, una recomendación concreta sobre el código.
3. **Asegurar:** cada corrección queda respaldada por una prueba automática que demuestra que el ataque ya no funciona (rama `security/hardening`).
4. **Reportar:** este documento, con un puntaje CVSS v3.1 por hallazgo y pasos de reproducción con `curl` y Postman (`postman/Pruebas_Seguridad.postman_collection.json`).

**Calificación:**
- puntaje base CVSS v3.1, calculado con la fórmula oficial de FIRST;
- severidad según la escala CVSS: Crítica 9.0–10, Alta 7.0–8.9, Media 4.0–6.9, Baja 0.1–3.9;
- los hallazgos de calidad sin impacto directo explotable se marcan como Baja o Informativa, sin puntaje.

---

## 3. Tabla de hallazgos

| ID | Hallazgo | OWASP 2025 | CVSS 3.1 | Vector | Severidad | Estado |
|---|---|---|---|---|---|---|
| H-01 | Acceso a datos de cualquier usuario (IDOR/BOLA), incluido el cambio de su contraseña | A01 Broken Access Control | **9.1** | `AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:N` | Crítica | Corregido |
| H-02 | Recarga y descuento de saldo sin autenticación | A01 Broken Access Control | **7.5** | `AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:H/A:N` | Alta | Corregido |
| H-03 | Compra y manejo del carrito a nombre de otro usuario | A01 Broken Access Control | **8.2** | `AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:H/A:N` | Alta | Corregido |
| H-04 | Creación, edición y borrado de productos sin autenticación | A01 Broken Access Control | **8.2** | `AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:H/A:L` | Alta | Corregido |
| H-05 | Servicio de notificación abierto: envío de SMS y correos arbitrarios | A01 / A06 Insecure Design | **7.2** | `AV:N/AC:L/PR:N/UI:N/S:C/C:N/I:L/A:L` | Alta | Corregido |
| H-06 | El login no emite token ni sesión | A07 Authentication Failures | **6.5** | `AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:L/A:N` | Media | Corregido |
| H-07 | Sin límite de intentos en el login (fuerza bruta) | A07 Authentication Failures | **5.3** | `AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N` | Media | Corregido |
| H-08 | Credenciales de la base de datos en el repositorio | A02 Security Misconfiguration | **5.5** | `AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N` | Media | Corregido (rotar clave local) |
| H-09 | Errores de negocio con HTTP 200 y `catch (Exception)` genérico | A10 Mishandling of Exceptional Conditions | — | — | Baja | Parcial (auth) |
| H-10 | `show-sql=true` y `ddl-auto=update` como configuración por defecto | A02 Security Misconfiguration | — | — | Informativa | Corregido |
| H-11 | `UsuarioRequest` acepta el campo `rol`, aunque el servidor lo ignora | A06 Insecure Design | — | — | Informativa | Corregido |

**Controles que ya estaban corregidos antes de esta evaluación** (commits del 17-nov-2026):
- el rol lo fija el servidor (`USER`) al registrar y no cambia al actualizar;
- la contraseña se revalida (mínimo 8 caracteres) al actualizar;
- el dinero se maneja con `BigDecimal` y `numeric(15,2)`;
- el descuento de saldo es atómico.

---

## 4. Detalle de hallazgos

> **Preparación para reproducir.** Levanta los tres servicios (ver README) y crea dos usuarios, la "víctima" y el "atacante". Usa tu propio correo y celular, o déjalos vacíos.
>
> ```bash
> curl -s -X POST http://localhost:8080/api/ecommerce/usuario/save -H "Content-Type: application/json" \
>   -d '{"nombre":"Victima","correo":"victima@example.com","clave":"ClaveVictima1","edad":30}'
> curl -s -X POST http://localhost:8080/api/ecommerce/usuario/save -H "Content-Type: application/json" \
>   -d '{"nombre":"Atacante","correo":"atacante@example.com","clave":"ClaveAtacante1","edad":25}'
> ```
> Anota el `id` que devuelve cada uno. En los comandos de abajo, `{V}` es el id de la víctima y `{A}` el del atacante.

### H-01: Acceso a datos de cualquier usuario y cambio de su contraseña (Crítica, 9.1)

**Dónde:** `auth/.../entry_points/UsuarioController.java`
- `GET /{id}` (línea 37);
- `DELETE /{id}` (línea 48);
- `PUT /update` (línea 58);
- `GET /saldo/{id}` (línea 83).

**Descripción:** los endpoints reciben el id del usuario en la URL o en el cuerpo y operan sobre él sin comprobar quién hace la petición. No existe ninguna credencial que comprobar (ver H-06). Es un IDOR, o BOLA en la terminología de OWASP API Security (API1:2023).

**Pasos para reproducir:**
```bash
# 1. leer los datos personales de la víctima sin autenticarse
curl -s http://localhost:8080/api/ecommerce/usuario/{V}

# 2. enumerar usuarios recorriendo ids
for i in 1 2 3 4 5; do curl -s http://localhost:8080/api/ecommerce/usuario/$i; echo; done

# 3. cambiarle la contraseña a la víctima (toma de cuenta)
curl -s -X PUT http://localhost:8080/api/ecommerce/usuario/update -H "Content-Type: application/json" \
  -d '{"id":{V},"clave":"ClaveDelAtacante1"}'

# 4. iniciar sesión como la víctima con la clave nueva
curl -s -X POST http://localhost:8080/api/ecommerce/usuario/login -H "Content-Type: application/json" \
  -d '{"correo":"victima@example.com","clave":"ClaveDelAtacante1"}'
```

**Evidencia:**
- paso 1: `[PENDIENTE: pegar respuesta obtenida]`
- paso 3: `[PENDIENTE: pegar respuesta obtenida]`
- paso 4: `[PENDIENTE: pegar respuesta obtenida]`

**Impacto:**
- exposición de datos personales de todos los clientes (nombre, correo, celular, edad, saldo), protegidos por la Ley 1581 de 2012;
- toma de cuenta de cualquier usuario;
- borrado de cuentas ajenas.

**Vector CVSS:** red (`AV:N`), sin complejidad (`AC:L`), sin privilegios (`PR:N`) ni interacción (`UI:N`). Confidencialidad alta, porque se leen los datos de todos los usuarios (`C:H`); integridad alta, porque se modifican y borran cuentas ajenas (`I:H`).

**Recomendación:**
- emitir un JWT en el login (H-06);
- en cada endpoint, permitir la operación solo si el `id` del token coincide con el del recurso o si el rol es `ADMIN` (por ejemplo, `@PreAuthorize`);
- responder `401` sin token y `403` con token de otro usuario.

### H-02: Recarga y descuento de saldo sin autenticación (Alta, 7.5)

**Dónde:** `UsuarioController.java`
- `PUT /saldo/recargar/{id}/{monto}` (línea 93);
- `PUT /saldo/descontar/{id}/{monto}` (línea 105).

**Descripción:** cualquiera puede sumar saldo a su cuenta o restarlo de otra. La validación de monto (> 0, dos decimales) funciona, pero no hay control de quién la pide.

**Pasos para reproducir:**
```bash
# recargarse 1.000.000 sin pagar
curl -s -X PUT http://localhost:8080/api/ecommerce/usuario/saldo/recargar/{A}/1000000
# dejar a la víctima sin saldo
curl -s -X PUT http://localhost:8080/api/ecommerce/usuario/saldo/descontar/{V}/1000
```

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]`

**Impacto:** fraude directo (saldo creado de la nada, compras sin pagar) y pérdida de dinero de los clientes.

**Vector CVSS:** sin privilegios ni interacción; el impacto es sobre la integridad del saldo (`I:H`), sin exposición de datos.

**Recomendación:**
- `recargar`: solo el rol `ADMIN` (o un flujo de pago real) y el servicio de catálogo, que la usa para reembolsar compras fallidas;
- `descontar`: solo el microservicio de catálogo, con un token de servicio, o `ADMIN`.

### H-03: Compra y manejo del carrito a nombre de otro usuario (Alta, 8.2)

**Dónde:** `catalogo/.../entry_points/carrito/CarritoController.java`, líneas 21 a 84 (`/crear`, `/{idUsuario}`, `/agregar`, `/actualizar`, `/quitar`, `/comprar`).

**Descripción:** el id del usuario viaja en la URL y el catálogo no verifica que quien llama sea ese usuario. Un atacante puede llenar el carrito de la víctima y confirmar la compra: el saldo se descuenta de la cuenta de la víctima.

**Pasos para reproducir:**
```bash
curl -s -X POST http://localhost:8081/api/ecommerce/carrito/crear/{V}
curl -s -X POST http://localhost:8081/api/ecommerce/carrito/agregar/{V}/1/1
curl -s -X POST http://localhost:8081/api/ecommerce/carrito/comprar/{V}
curl -s http://localhost:8080/api/ecommerce/usuario/saldo/{V}
```
(La víctima necesita saldo; se le puede recargar con H-02.)

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]`

**Impacto:** compras no autorizadas con dinero de terceros; también se pueden ver los carritos ajenos.

**Vector CVSS:** `C:L`, porque se ve el contenido del carrito de otro; `I:H`, porque se gasta el saldo de otro.

**Recomendación:** el catálogo debe validar el mismo JWT que emite auth y exigir que el `id` del token sea igual al `idUsuario` de la ruta, o que el rol sea `ADMIN`.

### H-04: Creación, edición y borrado de productos sin autenticación (Alta, 8.2)

**Dónde:** `catalogo/.../entry_points/producto/ProductoController.java`
- `POST /save` (línea 26);
- `PUT /update` (línea 61);
- `DELETE /{id}` (línea 74).

**Descripción:** las operaciones de administración del catálogo están abiertas.

**Pasos para reproducir:**
```bash
# poner el producto 1 en $1 (usa el nombre, descripcion y stock reales del producto; el caso de uso valida todos los campos)
curl -s -X PUT http://localhost:8081/api/ecommerce/producto/update -H "Content-Type: application/json" \
  -d '{"id":1,"nombre":"Mouse","descripcion":"Mouse inalambrico","precio":1,"stock":10}'
```

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]`

**Impacto:** manipulación de precios (comprar a $1), borrado del inventario e interrupción de las ventas.

**Recomendación:** escritura de productos solo con rol `ADMIN`; las consultas (`GET /all`, `GET /{id}`) pueden seguir públicas.

### H-05: Servicio de notificación abierto (Alta, 7.2)

**Dónde:** `notificacion/.../entry_points/NotificacionController.java`, `POST /enviar` (línea 21).

**Descripción:** el microservicio envía SMS (Twilio) y correos (SMTP) a cualquier destinatario y con cualquier texto, sin autenticar al que llama. Está pensado para uso interno (auth y catálogo), pero escucha en la red como cualquier otro servicio.

**Pasos para reproducir** (solo hacia tu propio correo o celular):
```bash
curl -s -X POST http://localhost:8082/api/ecommerce/notificacion/enviar -H "Content-Type: application/json" \
  -d '{"tipo":"prueba","email":"<tu-correo>","mensaje":"Mensaje que no envio el sistema","canal":"EMAIL"}'
```

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]`

**Impacto:**
- relay de spam o phishing que sale desde el remitente legítimo de la tienda, lo que hace creíble el engaño;
- costo económico por SMS;
- posible bloqueo de la cuenta de Twilio o del correo.

**Vector CVSS:** alcance cambiado (`S:C`), porque el daño recae sobre terceros (los destinatarios) y sobre servicios externos; `I:L` por el contenido falsificado y `A:L` por el agotamiento del saldo de Twilio.

**Recomendación:** aceptar solo peticiones con un token de servicio compartido (encabezado `X-Service-Token`, leído de una variable de entorno) y, en producción, no exponer el servicio fuera de la red interna.

### H-06: El login no emite token ni sesión (Media, 6.5)

**Dónde:** `UsuarioUseCase.loginUsuario` y `UsuarioController.loginUsuario` (línea 73).

**Descripción:** el login devuelve el texto "Usuario logueado exitosamente". No hay nada que el cliente pueda presentar después para demostrar quién es, así que ninguna otra operación puede verificarlo. Es la causa raíz de H-01 a H-04.

**Pasos para reproducir:**
```bash
curl -s -i -X POST http://localhost:8080/api/ecommerce/usuario/login -H "Content-Type: application/json" \
  -d '{"correo":"atacante@example.com","clave":"ClaveAtacante1"}'
```

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]`

**Recomendación:** emitir un JWT firmado (HS256 con un secreto de al menos 32 bytes, desde una variable de entorno) con `sub` = id, `rol` y vencimiento de 60 minutos. Responder `401` ante credenciales incorrectas.

### H-07: Sin límite de intentos en el login (Media, 5.3)

**Dónde:** `POST /login`.

**Descripción:** se pueden probar contraseñas sin límite, lo que permite fuerza bruta y relleno de credenciales.

**Pasos para reproducir:**
```bash
for i in $(seq 1 20); do curl -s -o /dev/null -w "%{http_code} " -X POST http://localhost:8080/api/ecommerce/usuario/login \
  -H "Content-Type: application/json" -d '{"correo":"victima@example.com","clave":"intento'$i'"}'; done
```

**Evidencia:** `[PENDIENTE: pegar respuesta obtenida]` (se esperan 20 respuestas sin bloqueo).

**Recomendación:** máximo 5 intentos por minuto por IP y correo (por ejemplo, con Bucket4j), y responder `429 Too Many Requests` cuando se supere.

### H-08: Credenciales de la base de datos en el repositorio (Media, 5.5)

**Dónde:** `auth/src/main/resources/application.properties` y `catalogo/src/main/resources/application.properties` (`spring.datasource.password=1234`). También están en el historial de git.

**Impacto:** si la misma clave se usa en otro entorno, quien tenga acceso al repositorio público accede a la base de datos. Hoy solo afecta al entorno local (de ahí `AV:L`).

**Recomendación:**
- leer `DB_USER` y `DB_PASSWORD` de variables de entorno y documentarlas en un `.env.example`;
- **cambiar la clave `1234` del PostgreSQL local**, porque sigue en el historial de git aunque se quite del archivo.

### H-09: Errores de negocio con HTTP 200 y `catch (Exception)` genérico (Baja)

**Dónde:** todos los controladores (por ejemplo, `UsuarioController` líneas 33 y 79).

**Descripción:**
- los rechazos de negocio responden `200 OK` con un texto en el cuerpo;
- en el login, `catch (Exception)` convierte cualquier error (incluso que la base esté caída) en "Falló el logueo" con `200`.

Los clientes, incluido el propio catálogo, tienen que adivinar si la operación funcionó revisando si el cuerpo empieza por `{`.

**Recomendación:**
- un `@RestControllerAdvice` con `400` (validación), `401`, `403`, `404` y `409` (correo duplicado), y cuerpo `{"error": "..."}`;
- no capturar `Exception` genérica.

### H-10: `show-sql=true` y `ddl-auto=update` por defecto (Informativa)

Exponen las sentencias SQL en los logs y permiten que Hibernate altere el esquema. Recomendación: desactivarlo por defecto y activarlo con variables de entorno solo en desarrollo.

### H-11: `UsuarioRequest` acepta `rol` (Informativa)

El servidor ya ignora el valor (el caso de uso fuerza el rol), pero el DTO público lo sigue declarando. Recomendación: quitar el campo para que el contrato de la API no sugiera que se puede enviar.

---

## 5. Plan de remediación priorizado

| Prioridad | Acción | Cierra |
|---|---|---|
| 1 | JWT en el login y validación del token en auth y catálogo | H-06, base de H-01 a H-04 |
| 2 | Autorización por dueño o `ADMIN` en usuarios y carrito; recargar solo `ADMIN` o el servicio de catálogo | H-01, H-02, H-03 |
| 3 | Escritura de productos solo `ADMIN` | H-04 |
| 4 | Token de servicio entre microservicios; notificación solo interna | H-05, y `descontar` desde catálogo (H-02) |
| 5 | Límite de intentos en el login | H-07 |
| 6 | Credenciales por variables de entorno y rotación de la clave local | H-08, H-10 |
| 7 | Manejo de errores con códigos HTTP correctos; quitar `rol` del DTO | H-09, H-11 |

Cada corrección se acompaña de una prueba automática (JUnit + MockMvc) que reproduce el ataque y comprueba que ahora responde `401`, `403` o `429`.

---

## 6. Correcciones y verificación

Las correcciones están en la rama `security/hardening`. Cada una tiene una prueba automática que reproduce el ataque y comprueba que ahora se rechaza.

| ID | Corrección | Prueba que lo demuestra |
|---|---|---|
| H-01 | `@PreAuthorize` con dueño o `ADMIN` en `GET/DELETE /{id}`, `PUT /update` y `GET /saldo/{id}` | `UsuarioControllerAutorizacionTest`: `get_sin_token_401`, `get_otro_usuario_403`, `update_con_id_ajeno_403`, `delete_otro_usuario_403`, `saldo_de_otro_usuario_403` |
| H-02 | `recargar` y `descontar` solo para `ADMIN` o el servicio de catálogo (token de servicio). Catálogo usa `recargar` para devolver el dinero si una compra falla después de cobrar | `recargar_como_user_403`, `recargar_como_admin_200`, `recargar_con_service_token_200_para_reembolso`, `descontar_como_user_403`, `descontar_con_service_token_200` |
| H-03 | catálogo valida el JWT de auth; todo `/carrito` exige que el token sea del dueño o de un `ADMIN` | `CatalogoSeguridadTest`: `comprar_sin_token_401`, `comprar_carrito_de_otro_403`, `ver_carrito_de_otro_403`, `comprar_carrito_propio_200` |
| H-04 | escritura de productos solo `ADMIN`; las consultas siguen públicas | `crear_producto_sin_token_401`, `crear_producto_como_user_403`, `crear_producto_como_admin_200`, `listar_productos_sin_token_200` |
| H-05 | filtro `X-Service-Token` en notificación (comparación de tiempo constante; sin token configurado no entra nadie); auth y catálogo lo envían | `NotificacionControllerTest`: `enviar_sin_token_401`, `enviar_token_invalido_401`; `NotificacionGatewayImplTest.notificar_envia_service_token`; `UsuarioGatewayImplTest.descontar_envia_service_token` |
| H-06 | el login devuelve un JWT HS256 (`sub` = id, `rol`, vence en 60 min); la firma y el vencimiento se validan | `UsuarioControllerSecurityTest`: `login_valido_devuelve_token`, `login_invalido_devuelve_401`, `token_vencido_da_401`, `token_con_firma_alterada_da_401`, `token_basura_da_401` |
| H-07 | Bucket4j: 5 intentos por minuto por IP y correo, `429` al superarlo | `LimiteLoginTest.sexto_intento_en_un_minuto_da_429` |
| H-08 | `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `SERVICE_TOKEN` por variables de entorno, con `.env.example` | revisión: `git grep 1234 -- '*.properties'` sin resultados. **Pendiente de Ian: cambiar la clave del PostgreSQL local**, porque `1234` sigue en el historial. |
| H-09 | auth: `ManejadorErrores` con `400`, `404` y `409` en formato `{"error": ...}`, y sin `catch (Exception)`. Catálogo entiende los `400` de auth. Catálogo y notificación siguen respondiendo `200` en sus propios rechazos de negocio | `ManejoErroresTest` (4 pruebas), `UsuarioGatewayImplTest.descontar_400_lanza_validacion_con_mensaje` |
| H-10 | `show-sql=false` y `ddl-auto` configurable por variable | configuración |
| H-11 | `rol` eliminado de `UsuarioRequest` | `ManejoErroresTest.rol_enviado_en_el_json_no_llega_al_dominio` |

**Prueba de punta a punta (ejecutada por el asistente de IA el 4-dic-2026, antes de la revisión de Ian).** Se levantaron los tres servicios sobre bases temporales y se repitieron los ataques con `curl`. Todos fueron rechazados:
- leer o cambiar la clave de otro usuario: `401`/`403`;
- recargar sin ser admin: `403`;
- comprar con el carrito de otro: `403`;
- crear productos sin token: `401`;
- notificación sin token: `401`;
- sexto login fallido: `429`.

El flujo legítimo sigue funcionando: registro, recarga por un admin, carrito y compra. La compra la hace catálogo llamando a auth con el token de servicio, y el saldo bajó de 500.000 a 400.000.

`[PENDIENTE: Ian repite la sección 4 sobre la rama security/hardening y pega las respuestas 401/403/429 obtenidas]`

**Riesgo residual:**
- el rol viaja en el token, así que si a un admin le quitan el rol o se borra un usuario, su token sigue sirviendo hasta que vence (60 minutos);
- el límite de intentos guarda un contador por cada combinación de IP y correo, sin expiración.

Ambos son aceptables para el alcance del proyecto.

**Resumen de pruebas automáticas:** auth 56, catálogo 42 y notificación 11; todas pasan. `AuthhApplicationTests` necesita PostgreSQL y las variables `DB_PASSWORD` y `JWT_SECRET`.
