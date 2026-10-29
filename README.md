# ms-rutaexpress-rabbit-admin

Administrador de RabbitMQ: crea y elimina colas (con DLQ opcional), exchanges y bindings por REST.

Spring Boot 3.3.5, Java 17+, Maven (`./mvnw`). Puerto local: **8087**. Responsable: Diego / Claude.

## Endpoints (`/api/rabbit`, rol `Admin`)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/queues` | crea cola `{name, durable?, deadLetter?}`; con `deadLetter=true` crea `<name>.dlq` enlazada a `cmd.dead.dlx` |
| GET | `/queues` | lista las colas con mensajes y consumidores (usa la API de management, `RABBITMQ_MGMT_PORT`) |
| GET | `/queues/{name}` | mensajes y consumidores de la cola |
| DELETE | `/queues/{name}` | elimina la cola |
| POST | `/exchanges` | crea exchange `{name, type: direct\|topic\|fanout, durable?}` |
| DELETE | `/exchanges/{name}` | elimina el exchange |
| POST | `/bindings` | crea binding `{exchange, queue, routingKey}` |
| DELETE | `/bindings?exchange=&queue=&routingKey=` | elimina el binding |

Validación: nombres `^[A-Za-z0-9._-]{1,200}$`, tipo de exchange permitido; 400 con detalle por campo, 404 si la cola o el exchange no existen, 502 si el broker rechaza la operación.

## Estructura

`web/` controlador y manejo de errores · `service/RabbitAdminService` (toda la lógica AMQP) · `dto/` solicitudes validadas · `config/SecurityConfig`.

## Perfiles y variables

- **por defecto (dev)**: sin seguridad (solo desarrollo local).
- **`secure`**: JWT de Azure AD y rol `Admin`. Variables: `AZURE_TENANT_ID`, `AZURE_API_AUDIENCE` (GUID de la API), `RABBITMQ_HOST/PORT/USER/PASS`. Ver `.env.example`.

## Pruebas

`./mvnw test`: 19 pruebas (servicio con `AmqpAdmin` simulado, seguridad y validación por HTTP). No necesitan broker.

## Ejecutar

```bash
./mvnw spring-boot:run
curl -X POST localhost:8087/api/rabbit/queues -H 'Content-Type: application/json' -d '{"name":"q.demo","deadLetter":true}'
```

Contrato en el repo `Cloud-Native-1` (`contratos/rabbitmq.md`).
