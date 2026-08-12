# Documento de Arquitectura de Software – Sistema de Pedidos

**Arquitectura de Software (estado real del código)** · V1.0

> Este documento describe **lo que está construido y corriendo**, a diferencia de `Arquitectura_Sistema_Pedidos_Comida.docx`, que describe la visión objetivo (5 servicios, Kafka, pagos, entregas). Úsalo para defender en la exposición exactamente lo que se puede demostrar en vivo.

---

## 1. Introducción General

### 1.1 Propósito del documento

Documentar la arquitectura realmente implementada del sistema de pedidos, para que la exposición se sustente en el código y no en funcionalidad no construida.

### 1.2 Alcance del sistema

El sistema permite: registrar/autenticar clientes, publicar un catálogo de productos (platos) y generar pedidos compuestos por uno o más ítems del catálogo, con seguimiento de estado (`PENDING → CONFIRMED → SHIPPED → DELIVERED`, o `CANCELLED`).

No incluye (ver [[Caso de negocio]] en el README raíz): pasarela de pagos, servicio de entregas/geolocalización, ni mensajería por eventos. Un cliente puede consultar productos de un único catálogo compartido — el modelo no distingue "restaurantes" como entidad propia.

### 1.3 Audiencia y nivel técnico esperado

Dirigido a quien evalúe o defienda el proyecto: desarrollador, docente/jurado con conocimientos intermedios de arquitectura distribuida, Spring Boot y Kubernetes.

---

## 2. Visión Arquitectónica General

### 2.1 Estilo arquitectónico utilizado

Microservicios, empaquetados en imágenes Docker, desplegados sobre el clúster de Kubernetes de un solo nodo que trae Docker Desktop (no un clúster gestionado en la nube). Cada servicio corre en su propio namespace.

### 2.2 Decisiones arquitectónicas clave

- **Un servicio por dominio**: `user-service`, `product-service`, `order-service`.
- **Base de datos por servicio**: cada uno con su propio contenedor PostgreSQL 15 (`userdb`, `productdb`, `orderdb`), sin acceso cruzado a esquemas ajenos — las referencias entre servicios (`created_by`, `user_id`, `product_id`) son lógicas, no foreign keys físicas.
- **Comunicación síncrona por REST** entre servicios (`RestTemplate`), no hay bus de eventos. `order-service` es el único que depende de los otros dos; `product-service` depende de `user-service`; `user-service` no depende de nadie.
- **Arquitectura interna hexagonal/por capas** dentro de cada servicio (`domain` / `application` / `infrastructure`), con un caso de uso (`UseCase`) por operación de negocio.

### 2.3 Diagrama de alto nivel

```mermaid
flowchart TB
    client["Cliente (Postman / navegador)"]

    subgraph k8s["Kubernetes (Docker Desktop, 1 nodo)"]
        subgraph nsUser["namespace: user-service"]
            userSvc["Pod user-service :8081\nJWT login + CRUD usuarios"]
        end
        subgraph nsProduct["namespace: product-service"]
            productSvc["Pod product-service :8082\nCRUD catálogo"]
        end
        subgraph nsOrder["namespace: order-service"]
            orderSvc["Pod order-service :8083\nCreación y seguimiento de pedidos"]
        end
    end

    pgUser[("PostgreSQL userdb\n:5434")]
    pgProduct[("PostgreSQL productdb\n:5433")]
    pgOrder[("PostgreSQL orderdb\n:5435")]

    client -- "NodePort :30081 REST" --> userSvc
    client -- "NodePort :30082 REST" --> productSvc
    client -- "NodePort :30083 REST" --> orderSvc

    productSvc -- "GET /api/users/{id} (valida dueño)" --> userSvc
    orderSvc -- "GET /api/users/{id}" --> userSvc
    orderSvc -- "GET /api/products/{id} (precio y stock)" --> productSvc

    userSvc --- pgUser
    productSvc --- pgProduct
    orderSvc --- pgOrder
```

*Cada servicio expone su REST vía un `Service` de tipo `NodePort`; las llamadas entre servicios usan DNS interno de Kubernetes (`<servicio>.<namespace>.svc.cluster.local`) definido en `ConfigMap`, no descubrimiento dinámico (no hay Eureka/Consul).*

---

## 3. Componentes del Sistema

### 3.1 Módulos principales y responsabilidades

| Servicio | Puerto (local/NodePort) | Responsabilidad | Entidad principal |
|---|---|---|---|
| `user-service` | 8081 / 30081 | Registro, login (emite JWT), CRUD de usuarios | `users` |
| `product-service` | 8082 / 30082 | CRUD de catálogo, validación de stock | `products` |
| `order-service` | 8083 / 30083 | Creación de pedidos, cálculo de totales, cambio de estado | `orders`, `order_items` |

### 3.2 Interfaces y APIs expuestas

Contratos REST simples (sin OpenAPI/Swagger generado); documentados de facto en `postman/micro-codigo.postman_collection.json`.

| Servicio | Endpoint | Método | Función |
|---|---|---|---|
| user-service | `/api/auth/login` | POST | Autentica y devuelve JWT |
| user-service | `/api/users` | GET / POST | Listar / crear usuario |
| user-service | `/api/users/{id}` | GET / PUT / DELETE | Leer / actualizar / eliminar usuario |
| product-service | `/api/products` | GET / POST | Listar / crear producto |
| product-service | `/api/products/available` | GET | Productos con stock disponible |
| product-service | `/api/products/{id}` | GET / PUT / DELETE | Leer / actualizar / eliminar producto |
| product-service | `/api/products/user/{userId}` | GET | Productos creados por un usuario |
| order-service | `/api/orders` | GET / POST | Listar / crear pedido |
| order-service | `/api/orders/{id}` | GET / DELETE | Leer / eliminar pedido |
| order-service | `/api/orders/user/{userId}` | GET | Pedidos de un usuario |
| order-service | `/api/orders/{id}/status` | PATCH | Cambiar estado del pedido |

Cada servicio expone además `/api/.../health` (endpoint propio) y `/actuator/health`, `/actuator/info`, `/actuator/metrics` (Spring Actuator).

### 3.3 Comunicación entre componentes

100% síncrona vía HTTP/REST con `RestTemplate`:

- `order-service → user-service`: valida que el usuario del pedido exista (`UserClient`).
- `order-service → product-service`: obtiene precio/stock de cada ítem (`ProductClient`).
- `product-service → user-service`: valida que el usuario creador del producto exista (`UserClient`).

No hay reintentos, *timeouts* explícitos, *circuit breaker* ni cola de mensajes — si el servicio dependiente no responde, la llamada lanza una excepción propia (`UserServiceException`, `ProductServiceException`) capturada por un `GlobalExceptionHandler` por servicio.

### 3.4 Integración con sistemas externos

Ninguna implementada. No hay pasarela de pagos ni servicio de geolocalización en el código (sí descritas como visión en el documento de arquitectura original).

---

## 4. Detalle del Estilo Arquitectónico

### 4.1 Arquitectura interna de cada servicio

Cada microservicio replica la misma organización interna (arquitectura hexagonal / por capas):

```
com.tecsup.app.micro.<servicio>/
├── domain/            → modelo de negocio puro, interfaces de repositorio, excepciones
├── application/        → casos de uso (un UseCase por operación) y un ApplicationService que los orquesta
└── infrastructure/
    ├── web/            → controllers, DTOs, mappers, manejo global de excepciones
    ├── persistence/    → entidades JPA, repositorios Spring Data, implementación del repositorio de dominio
    ├── client/          → clientes REST hacia otros servicios (solo en product-service y order-service)
    └── config/ | security/ → configuración de beans, JWT (solo en user-service)
```

El dominio no depende de JPA ni de Spring Web; la conversión entre capas se hace con *mappers* dedicados (`MapStruct`/manuales).

### 4.2 Arquitectura de Microservicios

- Cada servicio: **namespace propio**, `Deployment` con **1 réplica**, `Service` `NodePort`, `ConfigMap` (config no sensible) y `Secret` (credenciales de BD) independientes.
- Imagen Docker *multi-stage*: build con Maven, runtime `eclipse-temurin` JRE Alpine.
- `imagePullPolicy: Never` — las imágenes se construyen y cargan localmente, no se publican a un *registry*.
- Orquestación con el Kubernetes integrado de Docker Desktop (un solo nodo `docker-desktop`), no un clúster multi-nodo real.
- Existe además una carpeta `aws-eks/` con manifiestos y una guía paso a paso para replicar el mismo despliegue en AWS EKS (cluster gestionado, IAM, Ingress) — es **material de referencia/tutorial**, no el ambiente que se demuestra en la exposición.

---

## 5. Seguridad

### 5.1 Autenticación y autorización

- `user-service` implementa login con JWT (`JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`) — emite el token y protege sus propios endpoints.
- **Gap real**: `product-service` y `order-service` no tienen filtro JWT ni `SecurityConfig` propios — sus endpoints REST no validan el token emitido por `user-service`. Hoy la autenticación no está propagada a todo el sistema; para la exposición, decir explícitamente que es un punto de mejora conocido, no presentarlo como resuelto.
- No hay autorización por roles implementada (el documento de visión la menciona, el código no).

---

## 6. Escalabilidad y Rendimiento

### 6.1 Estrategias de escalabilidad

Cada `Deployment` está fijado en `replicas: 1`. No hay `HorizontalPodAutoscaler` configurado — el escalado horizontal es posible por diseño (los servicios son *stateless*, el estado vive en Postgres) pero no está activado.

### 6.2 Balanceo de carga

Exposición vía `Service` `NodePort` de Kubernetes (balancea entre pods de un mismo servicio si hubiera más de una réplica). No hay Nginx ni Ingress Controller desplegado.

### 6.3 Tolerancia a fallos y alta disponibilidad

Con 1 réplica por servicio no hay alta disponibilidad real. Kubernetes reinicia pods caídos (`livenessState`/`readinessState` vía Actuator, usados en los *probes* del `Deployment`), pero no hay *circuit breaker* (Resilience4j/Hystrix) ni reintentos configurados en las llamadas REST entre servicios — un fallo aguas abajo se propaga como error 5xx.

---

## 7. DevOps y Despliegue

### 7.1 Estrategia de CI/CD

No implementada. Build y despliegue son manuales: `mvn clean package` → `docker build` → `kubectl apply -f k8s/`. No existen workflows de GitHub Actions en el repositorio.

### 7.2 Infraestructura como código

Manifiestos Kubernetes planos (`00-namespace.yaml` … `04-service.yaml` por servicio) y `docker-compose.yml` para las bases de datos de desarrollo. No se usa Helm.

### 7.3 Ambientes de despliegue

Un solo ambiente real y activo: **local**, sobre Kubernetes de Docker Desktop (`environment: local` en los namespaces). Los `application-kubernetes.yaml` de cada servicio ya están preparados con variables de entorno para un futuro ambiente productivo, pero staging/producción no existen desplegados hoy.

---

## 8. Calidad y Mantenibilidad

### 8.1 Estrategias de pruebas

Cada servicio trae únicamente la prueba generada por Spring Initializr (`contextLoads()`), que solo verifica que el contexto de Spring levante. No hay pruebas unitarias de casos de uso ni pruebas de integración entre servicios.

### 8.2 Observabilidad

Spring Boot Actuator expone `/actuator/health`, `/info` y `/metrics` en cada servicio (usados por los *probes* de Kubernetes). **No** hay Prometheus, Grafana ni Zipkin/tracing distribuido integrados en el `pom.xml` de ningún servicio — si se quiere trazabilidad entre los 3 servicios para una llamada de `order-service`, hoy solo se puede seguir por logs (`logging.level` configurado por servicio).

---

## 9. Anexos y Referencias

### 9.1 Glosario

- **NodePort**: tipo de `Service` de Kubernetes que expone un puerto fijo en cada nodo del clúster hacia el exterior.
- **ConfigMap / Secret**: objetos de Kubernetes para inyectar configuración no sensible / sensible como variables de entorno.
- **UseCase**: clase que encapsula una única operación de negocio, patrón usado en la capa `application` de cada servicio.
- **RestTemplate**: cliente HTTP síncrono de Spring usado para las llamadas entre microservicios.

### 9.2 Referencias

- Documento de visión original: `docs/Arquitectura_Sistema_Pedidos_Comida.docx`.
- Guion de exposición: `docs/Guion_Exposicion.docx`.

### 9.3 Documentación técnica relacionada

- Colección Postman con ejemplos de todos los endpoints: `postman/micro-codigo.postman_collection.json`.
- Manifiestos de despliegue local: `user-service/k8s/`, `product-service/k8s/`, `order-service/k8s/`.
- Guía de referencia para despliegue en AWS EKS: `aws-eks/README.md`.
- Base de datos de desarrollo: `docker-compose.yml` (Postgres × 3 + pgAdmin).
