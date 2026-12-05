# E-commerce · Backend de microservicios

Backend de un e-commerce construido con **Java 21 + Spring Boot 4.2** en arquitectura de **microservicios**,
base de datos **MariaDB** (una base por servicio), **Docker Compose** para levantar todo con un solo comando y
**CI/CD con GitHub Actions**. Expone una API REST documentada con **OpenAPI/Swagger** que consume el frontend
Angular ([ecommerce-front-end](https://github.com/cristianguzma09/ecommerce-front-end)).

## Contenido

- [Arquitectura](#arquitectura)
- [Requisitos cubiertos](#requisitos-cubiertos)
- [Reglas de descuento](#reglas-de-descuento)
- [Ejecucion con Docker](#ejecucion-con-docker)
- [Ejecucion local sin Docker](#ejecucion-local-sin-docker)
- [API REST](#api-rest)
- [Pruebas y calidad](#pruebas-y-calidad)
- [CI/CD y flujo de trabajo (DevOps)](#cicd-y-flujo-de-trabajo-devops)
- [Estructura del proyecto](#estructura-del-proyecto)

## Arquitectura

```mermaid
flowchart LR
    FE[Frontend Angular<br/>:4200] -->|JWT Bearer| GW[api-gateway<br/>:8080<br/>rutas, CORS, Swagger]
    GW --> US[user-service<br/>:8081]
    GW --> PS[product-service<br/>:8082]
    GW --> IS[inventory-service<br/>:8083]
    GW --> OS[order-service<br/>:8084]
    GW --> AS[audit-service<br/>:8085]
    PS -->|alta de inventario| IS
    OS -->|precios| PS
    OS -->|descontar / reintegrar stock| IS
    US & PS & IS & OS -.->|eventos de auditoria| AS
    US --- DB1[(users_db)]
    PS --- DB2[(products_db)]
    IS --- DB3[(inventory_db)]
    OS --- DB4[(orders_db)]
    AS --- DB5[(audit_db)]
```

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `api-gateway` | 8080 | Punto de entrada unico (Spring Cloud Gateway). Enruta `/api/**`, aplica CORS y publica el Swagger agregado. No expone las rutas `/internal/**`. |
| `user-service` | 8081 | Login, registro de clientes, gestion de usuarios y emision de JWT. |
| `product-service` | 8082 | CRUD de productos, busqueda por criterios y reporte de productos activos. |
| `inventory-service` | 8083 | Existencias por producto, ajustes y kardex de movimientos. Descuento atomico de stock (sin sobreventa). |
| `order-service` | 8084 | Ordenes, pedido aleatorio, reglas de descuento parametrizables y reportes de ventas. |
| `audit-service` | 8085 | Bitacora centralizada de auditoria. |
| `common-lib` | - | Libreria compartida: seguridad JWT, manejo de errores, auditoria JPA, cliente de auditoria, OpenAPI. |

**Decisiones de diseno**

- **Database per service**: cada microservicio es dueno de su esquema y lo versiona con **Flyway**.
  En desarrollo comparten una sola instancia de MariaDB para ahorrar recursos.
- **Seguridad stateless**: `user-service` firma un JWT (HS256) con el usuario y su rol (`ADMIN` / `CUSTOMER`);
  cada servicio lo valida por si mismo con Spring Security OAuth2 Resource Server y autoriza con `@PreAuthorize`.
  El token se propaga automaticamente en las llamadas entre servicios.
- **Consistencia entre servicios (saga simple)**: al crear una orden se descuenta el stock en `inventory-service`;
  si la transaccion local de la orden falla despues, se ejecuta una compensacion que reintegra el stock.
  Cancelar una orden tambien reintegra las existencias.
- **Auditoria en dos niveles**: (1) cada tabla guarda `created_at/by` y `updated_at/by` (Spring Data JPA Auditing);
  (2) cada accion de negocio (login, CRUD, ordenes, ajustes de stock, cambios de descuento) se envia de forma
  asincrona al `audit-service` y se consulta en `GET /api/audit`.
- **Strategy pattern** para los descuentos: cada regla es un componente `DiscountRule`; agregar una nueva no
  requiere modificar el calculo.

## Requisitos cubiertos

| Requisito de la prueba | Implementacion |
|---|---|
| Gestion de productos, inventarios y ordenes | `product-service`, `inventory-service`, `order-service` |
| a) Login | `POST /api/auth/login` (JWT) |
| b) Creacion de usuario | `POST /api/auth/register` (cliente) y `POST /api/users` (admin, cualquier rol) |
| c) Gestion de usuarios | `GET/PUT/DELETE /api/users/{id}` (ADMIN) |
| d) CRUD | Productos, usuarios, inventario (ajuste) y ordenes (crear, consultar, cancelar) |
| e.i) Reporte productos activos | `GET /api/reports/active-products` |
| e.ii) Top 5 mas vendidos | `GET /api/reports/top-products` |
| e.iii) Top 5 clientes frecuentes | `GET /api/reports/top-customers` |
| f) Busqueda por distintos criterios | `GET /api/products?name=&category=&minPrice=&maxPrice=&active=` |
| g) Auditoria | `audit-service` + campos de auditoria en todas las tablas + kardex de inventario |
| Descuentos (10%, 50%, 5%) | Ver [reglas de descuento](#reglas-de-descuento) |
| Versionamiento | Git con ramas `main` / `dev` / `feature/*`, PRs, Conventional Commits y tags semanticos |
| Pruebas unitarias | JUnit 5 + Mockito + MockMvc, cobertura con JaCoCo |
| CI/CD, contenerizacion, analisis estatico, documentacion | GitHub Actions, Docker Compose, SpotBugs + CodeQL, este README + Swagger |

## Reglas de descuento

El administrador parametriza un rango de tiempo (`PUT /api/discounts/config`). Por defecto queda activo
desde el dia de la instalacion y durante 30 dias.

| Caso | Dentro del rango | Fuera del rango |
|---|---|---|
| Orden normal | 10% (`TIME_RANGE_10`) | 0% |
| Pedido aleatorio (`POST /api/orders/random`) | 50% (`RANDOM_ORDER_50`, reemplaza el 10%) | 0% |
| Cliente frecuente | +5% adicional (`FREQUENT_CUSTOMER_5`) | 0% |

- Interpretacion: la prueba indica que "los descuentos solo aplicaran si la orden queda registrada dentro del rango
  de tiempo definido", por lo que **ningun** descuento aplica fuera del rango. Los limites del rango son inclusivos.
- **Cliente frecuente**: cliente con al menos `frequentCustomerMinOrders` ordenes previas no canceladas
  (por defecto 3, configurable).
- Los descuentos se suman: orden normal de cliente frecuente = 15%; pedido aleatorio de cliente frecuente = 55%.
- **Pedido aleatorio**: el sistema elige entre 1 y 3 productos activos con existencias y entre 1 y 3 unidades de
  cada uno, sin superar el stock disponible.
- Cada orden guarda subtotal, porcentaje, valor del descuento, total y la lista `appliedDiscounts`.

## Ejecucion con Docker

Requisitos: Docker Engine con el plugin Compose. **En Windows funciona** de dos formas: Docker Desktop, o Docker
Engine instalado dentro de **WSL2** (Ubuntu). Con WSL2 ejecute los comandos desde la terminal de Ubuntu,
idealmente con el repositorio clonado dentro del sistema de archivos de Linux (`~/...`) para mejor rendimiento.
No necesita Java ni Maven instalados: la imagen compila el proyecto.

```bash
git clone https://github.com/cristianguzma09/ecommerce-back-end.git
cd ecommerce-back-end
cp .env.example .env          # opcional: cambie contrasenas y JWT_SECRET
docker compose up -d --build  # la primera vez tarda unos minutos (descarga dependencias)
docker compose ps             # espere a que todos esten "healthy"
```

| URL | Descripcion |
|---|---|
| http://localhost:8080/swagger-ui.html | Swagger UI agregado de todos los servicios |
| http://localhost:8080/api/... | API REST (para el frontend) |
| http://localhost:8090 | phpMyAdmin (usuario `ecommerce` / `ecommerce`, o `root` / `MARIADB_ROOT_PASSWORD`) |
| localhost:3307 | MariaDB para un cliente SQL externo |

**Usuarios semilla**: `admin` / `Admin123!` (ADMIN) y `cliente` / `Cliente123!` (CUSTOMER).
El catalogo trae 12 productos de ejemplo con existencias.

Consumo aproximado: ~1.8 GB de RAM para todo el stack (cada servicio limitado a 512 MB).
Comandos utiles:

```bash
docker compose logs -f order-service   # ver logs de un servicio
docker compose down                    # detener (conserva los datos)
docker compose down -v                 # detener y borrar la base de datos
docker image prune -f                  # liberar espacio de imagenes intermedias
```

La red Docker se llama `ecommerce-net`; el `docker-compose` del frontend puede unirse a ella como red externa
y apuntar su proxy a `http://api-gateway:8080`.

## Ejecucion local sin Docker

Requisitos: JDK 21, Maven 3.9+ y una MariaDB local con las bases creadas por
[`docker/mariadb/01-init-databases.sql`](docker/mariadb/01-init-databases.sql) y el usuario `ecommerce/ecommerce`.

```bash
mvn clean install -DskipTests
java -jar audit-service/target/audit-service.jar &
java -jar user-service/target/user-service.jar &
java -jar inventory-service/target/inventory-service.jar &
java -jar product-service/target/product-service.jar &
java -jar order-service/target/order-service.jar &
java -jar api-gateway/target/api-gateway.jar &
```

Variables de entorno principales: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `*_SERVICE_URL`,
`CORS_ALLOWED_ORIGINS` (ver `.env.example` y los `application.yml`).

## API REST

Todas las rutas pasan por el gateway (`http://localhost:8080`). Autenticacion: `Authorization: Bearer <token>`.
Fechas en ISO-8601 sin zona (`2026-12-05T10:00:00`, hora de Colombia). Errores con el formato
`{ "status", "message", "timestamp", "errors"? }`.

| Metodo y ruta | Rol | Descripcion |
|---|---|---|
| `POST /api/auth/login` | publico | `{username, password}` → `{token, username, role, expiresIn}` |
| `POST /api/auth/register` | publico | `{username, password, email, fullName}` → usuario CUSTOMER |
| `GET /api/users/me` | autenticado | Usuario actual |
| `GET/POST /api/users`, `GET/PUT/DELETE /api/users/{id}` | ADMIN | Gestion de usuarios (password opcional en PUT) |
| `GET /api/products?name=&category=&minPrice=&maxPrice=&active=` | publico | Busqueda (criterios opcionales) |
| `GET /api/products/{id}` | publico | Detalle |
| `POST/PUT /api/products[/{id}]`, `DELETE /api/products/{id}` | ADMIN | CRUD (`initialStock` opcional al crear; DELETE = inactivar) |
| `GET /api/inventory`, `GET /api/inventory/{productId}` | autenticado | Existencias |
| `PUT /api/inventory/{productId}` | ADMIN | `{quantity, reason?}` fija la cantidad |
| `GET /api/inventory/{productId}/movements` | ADMIN | Kardex |
| `GET /api/orders`, `GET /api/orders/{id}` | autenticado | ADMIN ve todas; CUSTOMER solo las propias |
| `POST /api/orders` | autenticado | `{items:[{productId, quantity}]}` |
| `POST /api/orders/random` | autenticado | Pedido aleatorio (sin body) |
| `PATCH /api/orders/{id}/cancel` | autenticado | Cancela y reintegra stock |
| `GET /api/discounts/config` | autenticado | Rango vigente y si aplica en este momento |
| `PUT /api/discounts/config` | ADMIN | `{startDate, endDate, active, frequentCustomerMinOrders?}` |
| `GET /api/reports/active-products` | autenticado | Productos activos |
| `GET /api/reports/top-products` | ADMIN | Top 5 mas vendidos `{productId, productName, totalQuantity, totalSales}` |
| `GET /api/reports/top-customers` | ADMIN | Top 5 clientes `{username, ordersCount, totalSpent}` |
| `GET /api/audit?entity=&username=&action=&from=&to=` | ADMIN | Bitacora (max. 500, recientes primero) |

Ejemplo rapido:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"cliente","password":"Cliente123!"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
curl -s -X POST localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":2,"quantity":2}]}'
```

## Pruebas y calidad

```bash
mvn verify
```

- **Pruebas unitarias** (JUnit 5, Mockito, AssertJ, MockMvc): reglas de descuento (incluidos limites del rango),
  creacion/cancelacion de ordenes y pedido aleatorio, login y gestion de usuarios, emision y validacion de JWT,
  productos, inventario (sin sobreventa), auditoria, seguridad por rol en controladores y validaciones.
- **Cobertura**: JaCoCo, reporte en `*/target/site/jacoco/index.html`.
- **Analisis estatico**: SpotBugs (falla el build si encuentra errores) y CodeQL (seguridad) en GitHub Actions.

## CI/CD y flujo de trabajo (DevOps)

**Ramas (GitFlow simplificado)**

- `main`: version estable, solo recibe merges desde `dev` mediante PR. Cada release se etiqueta `vX.Y.Z`.
- `dev`: integracion. Recibe PRs de las ramas de trabajo.
- `feature/*`, `fix/*`: una rama por funcionalidad o correccion.
- Mensajes de commit con [Conventional Commits](https://www.conventionalcommits.org/es/) (`feat:`, `fix:`, `test:`, `ci:`, `docs:`).
- Versionado semantico ([SemVer](https://semver.org/lang/es/)): `MAJOR.MINOR.PATCH`.

**Pipelines** (`.github/workflows`)

| Workflow | Disparador | Que hace |
|---|---|---|
| `ci.yml` | push a `main`, `dev`, `feature/**`; PR a `main`/`dev` | `mvn verify` (compila, pruebas, JaCoCo, SpotBugs), publica reportes y construye las imagenes Docker |
| `codeql.yml` | push/PR a `main`/`dev` y semanal | Analisis de seguridad CodeQL |
| `cd.yml` | tag `v*.*.*` | Pruebas, publica las imagenes en GitHub Container Registry (`ghcr.io`) y crea el Release |

Dependabot mantiene actualizadas las dependencias de Maven y las acciones de GitHub (PRs hacia `dev`).

Publicar una version:

```bash
git checkout main && git pull
git tag -a v1.0.0 -m "v1.0.0" && git push origin v1.0.0
```

## Estructura del proyecto

```
ecommerce-back-end/
├── pom.xml                  # POM padre (multi-modulo)
├── common-lib/              # seguridad, errores, auditoria, OpenAPI
├── api-gateway/
├── user-service/            # cada servicio: domain, repository, dto, service, web, db/migration
├── product-service/
├── inventory-service/
├── order-service/           # + discount/ (reglas de descuento)
├── audit-service/
├── docker/mariadb/          # script de creacion de bases de datos
├── Dockerfile               # imagen multi-etapa comun (--build-arg MODULE=...)
├── docker-compose.yml
├── config/                  # configuracion de SpotBugs
└── .github/                 # workflows de CI/CD, Dependabot y plantilla de PR
```
