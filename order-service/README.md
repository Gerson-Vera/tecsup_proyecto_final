# ORDER SERVICE - KUBERNETES

Microservicio de gestión de órdenes de compra. Depende de **user-service** (valida el usuario)
y **product-service** (valida productos y obtiene precios actuales).

### 1.- Pre-requisitos

#### Verificar que user-service y product-service están ejecutándose

```
# Verificar que user-service está en Kubernetes
kubectl get all -n user-service
curl http://localhost:30081/api/users

# Verificar que product-service está en Kubernetes
kubectl get all -n product-service
curl http://localhost:30082/api/products
```

### 2.- Iniciar PostgreSQL para orderdb

```
# Desde el directorio raíz del proyecto
docker-compose up -d

# Ver logs
docker logs postgres-order-dev
```

#### Crear las tablas

Ejecutar en orden contra la base `orderdb` (puerto 5435):
```
order-service/database/V1__CREATE_TABLES.sql
order-service/database/V2__ADD_INDEXES.sql
order-service/database/V3__INSERT_DATA.sql   # datos de prueba (opcional)
```

### 3.- Compilar

```
cd order-service
mvn clean package -DskipTests
```

### 4.- Dockerizar order-service

```
# Construir imagen
docker build -t order-service:1.0 .
```

#### Probar la imagen Docker

```
docker run -p 8083:8083 \
  -e SPRING_PROFILES_ACTIVE=kubernetes \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5435/orderdb \
  -e DB_USERNAME=postgres \
  -e DB_PASSWORD=postgres \
  -e USER_SERVICE_URL=http://host.docker.internal:30081 \
  -e PRODUCT_SERVICE_URL=http://host.docker.internal:30082 \
  order-service:1.0

# En otra terminal, probar
curl http://localhost:8083/actuator/health

# Ctrl+C para detener
```

### 5.- Desplegar en Kubernetes

```
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-configmap.yaml
kubectl apply -f k8s/02-secret.yaml
kubectl apply -f k8s/03-deployment.yaml
kubectl apply -f k8s/04-service.yaml
```

- Verificar pods y logs
```
kubectl get pods -n order-service
kubectl logs -f <POD_NAME> -n order-service
```

- En caso necesites redesplegar:
```
kubectl rollout restart deployment order-service -n order-service
```

### 6.- Probar Order Service

```
# Health check
curl http://localhost:30083/actuator/health

# Listar órdenes
curl http://localhost:30083/api/orders

# Crear una orden (valida userId en user-service y cada productId en product-service)
curl.exe -s -X POST http://localhost:30083/api/orders ^
  -H "Content-Type: application/json" ^
  -d "{\"userId\": 1, \"items\": [{\"productId\": 1, \"quantity\": 2}, {\"productId\": 3, \"quantity\": 1}]}"

# Obtener una orden por id
curl http://localhost:30083/api/orders/1

# Obtener órdenes de un usuario
curl http://localhost:30083/api/orders/user/1

# Actualizar el estado de una orden
curl.exe -s -X PATCH http://localhost:30083/api/orders/1/status ^
  -H "Content-Type: application/json" ^
  -d "{\"status\": \"CONFIRMED\"}"
```

### Endpoints

| Método | Ruta                       | Descripción                                   |
|--------|----------------------------|------------------------------------------------|
| GET    | /api/orders                | Lista todas las órdenes                        |
| GET    | /api/orders/{id}           | Obtiene una orden por id                       |
| GET    | /api/orders/user/{userId}  | Lista las órdenes de un usuario                |
| POST   | /api/orders                | Crea una orden (valida usuario y productos)    |
| PATCH  | /api/orders/{id}/status    | Actualiza el estado de una orden               |
| DELETE | /api/orders/{id}           | Elimina una orden                              |
| GET    | /api/orders/health         | Health check simple                            |

### Validaciones al crear una orden

1. `userId` debe existir en **user-service** (`GET /api/users/{id}`) → si no existe, responde `404`.
2. Cada `productId` debe existir en **product-service** (`GET /api/products/{id}`) → si no existe, responde `404`.
3. El precio unitario y el nombre del producto se toman siempre del Product Service (no se confía en datos enviados por el cliente).
4. Si User Service o Product Service no responden, se retorna `503 Service Unavailable`.
