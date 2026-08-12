
## 0: Caso de negocio

Este proyecto implementa un **subconjunto** del caso "Sistema de Pedidos de Comida" descrito en el documento de arquitectura (`docs/Arquitectura_Sistema_Pedidos_Comida.docx`): un cliente se registra/inicia sesión, consulta un catálogo (menú) y genera un pedido con uno o más ítems.

Mapeo de entidades del caso al modelo implementado:

| Concepto del caso            | Servicio          | Entidad                    |
|-------------------------------|-------------------|-----------------------------|
| Cliente                       | `user-service`    | `users`                     |
| Plato / producto del menú     | `product-service` | `products`                  |
| Pedido y sus ítems             | `order-service`   | `orders`, `order_items`     |

**Fuera de alcance en esta implementación** (sí están descritos en el documento de arquitectura, pero no construidos en código): Servicio de Pagos, Servicio de Entregas, mensajería asíncrona con Kafka, e integración con Stripe/geolocalización. La comunicación entre servicios aquí es síncrona vía REST (`RestTemplate`), no basada en eventos.

## 1: Diagrama de comunicación

```
┌────────────────────────────────────────────────────────────────────┐
│                              Localhost                              │
└────────────────────────────────────────────────────────────────────┘
             │                       │                       │
     localhost:30081         localhost:30082         localhost:30083
             │                       │                       │
             ▼                       ▼                       ▼
    ┌────────────────┐      ┌────────────────┐      ┌────────────────┐
    │  user-service  │      │ product-service│      │  order-service │
    │  namespace     │      │  namespace     │      │  namespace     │
    │  (1 pod :8081) │      │  (1 pod :8082) │      │  (1 pod :8083) │
    └────────┬───────┘      └────────┬───────┘      └────────┬───────┘
             │                       │                       │
             ▼                       ▼                       ▼
    ┌────────────────┐      ┌────────────────┐      ┌────────────────┐
    │   PostgreSQL   │      │   PostgreSQL   │      │   PostgreSQL   │
    │  host:5434     │      │  host:5433     │      │  host:5435     │
    │    userdb      │      │   productdb    │      │    orderdb     │
    └────────────────┘      └────────────────┘      └────────────────┘
```

Llamadas REST entre servicios (síncronas, vía `RestTemplate`; omitidas arriba para no cruzar líneas):

```
product-service  ──GET /api/users/{id}────────►  user-service
order-service    ──GET /api/users/{id}────────►  user-service
order-service    ──GET /api/products/{id}─────►  product-service
```
