# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).

## [1.0.0] - Sin publicar

### Agregado
- Microservicios: api-gateway, user-service, product-service, inventory-service, order-service y audit-service.
- Login con JWT, registro y gestion de usuarios por rol.
- CRUD y busqueda de productos; inventario con kardex; ordenes con pedido aleatorio y cancelacion.
- Reglas de descuento parametrizables (10%, 50%, +5% cliente frecuente).
- Reportes: productos activos, top 5 productos y top 5 clientes.
- Auditoria centralizada.
- Docker Compose con MariaDB y phpMyAdmin.
- CI/CD con GitHub Actions, pruebas unitarias, JaCoCo, SpotBugs y CodeQL.
