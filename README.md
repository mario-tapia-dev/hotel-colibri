# Hotel Colibrí · Arquitectura Orientada a Servicios

Sistema de reservas: una API REST (Spring Boot + MySQL) que compone dos servicios SOAP (Python + spyne).

**Integrantes:** 
Mario Alberto Tapia Turrent
Maximiliano Dector Valles
Ricardo Omar Medina Gutierrez

## Estructura
```
soap/   divisas_service.py (8001) · pagos_service.py (8002) · probar_*.py
api/    API REST Spring Boot (8080) · WSDL en src/main/resources/wsdl/
docs/   arquitectura_y_diseno.pdf · hotel-colibri.postman_collection.json · evidencias/
```

## Requisitos
Python 3.11 (spyne no funciona con 3.12+), Java 21, MySQL 8 y Maven (o `mvnw`).

## 1. Base de datos
La API crea la base `hotel_colibri` y las tablas al arrancar (`createDatabaseIfNotExist` + JPA `update`) y carga las
habitaciones 101, 102 y 201. Solo se necesita un servidor MySQL en marcha, por ejemplo:
```bash
docker run -d --name mysql-hotel -p 3306:3306 -e MYSQL_ROOT_PASSWORD=<su_clave> mysql:8
```
Credenciales por variables de entorno (no hay contraseñas en el repositorio):

| Variable | Por defecto |
|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `hotel_colibri` |
| `DB_USER` / `DB_PASSWORD` | `root` / _(vacía)_ |
| `DIVISAS_URL` / `PAGOS_URL` | `http://localhost:8001/` / `http://localhost:8002/` |
| `DDL_AUTO` | `update` (use `create` para empezar de cero en cada arranque) |

## 2. Servicios SOAP
```bash
cd soap
python3.11 -m venv venv && source venv/bin/activate     # Windows: venv\Scripts\activate
pip install -r requirements.txt
python divisas_service.py     # terminal 1 · WSDL http://localhost:8001/?wsdl
python pagos_service.py       # terminal 2 · WSDL http://localhost:8002/?wsdl
python probar_divisas.py      # (opcional) prueba todos los casos y Faults de divisas
python probar_pagos.py        # (opcional) prueba todas las operaciones y Faults de pagos
```

## 3. API REST
```bash
cd api
export DB_PASSWORD=<su_clave>          # Windows PowerShell: $env:DB_PASSWORD="<su_clave>"
./mvnw spring-boot:run                 # Windows: mvnw.cmd spring-boot:run
```
- OpenAPI (JSON): http://localhost:8080/v3/api-docs · Swagger UI: http://localhost:8080/swagger-ui.html
- Si un servicio SOAP cambia su WSDL: `curl "http://localhost:8001/?wsdl" -o api/src/main/resources/wsdl/divisas.wsdl` (igual con pagos en el 8002).

## 4. Pruebas
Importar `docs/hotel-colibri.postman_collection.json` y ejecutarla **en orden** con el Runner (las peticiones 00a y 00b
preparan datos). Para el caso 18, detener `divisas_service.py` antes de ejecutarlo.
Para repetir la colección: reiniciar la API con `DDL_AUTO=create` y reiniciar `pagos_service.py` (guarda datos en memoria).
Guardar las capturas en `docs/evidencias/`. Las fechas de los casos son de enero de 2027; si ya pasaron, ajustarlas.

## Recursos de la API (resumen)
| Método y URI | Descripción | Códigos |
|---|---|---|
| `POST/GET /api/v1/habitaciones` · `GET/PUT/DELETE /api/v1/habitaciones/{id}` | Alta, consulta, modificación; DELETE desactiva | 201, 200, 204, 404, 409 |
| `GET /api/v1/habitaciones/disponibles?entrada=&salida=&huespedes=` | Disponibilidad | 200, 400 |
| `POST/GET /api/v1/huespedes` · `GET/PUT /api/v1/huespedes/{id}` | Huéspedes | 201, 200, 400, 404, 409 |
| `POST /api/v1/reservas` · `GET /api/v1/reservas?estado=&huespedId=` · `GET /api/v1/reservas/{id}` | Crear (Location), listar, consultar | 201, 200, 400, 404, 409, 422 |
| `GET /api/v1/divisas` | Monedas (SOAP Divisas) | 200, 503 |
| `GET /api/v1/reservas/{id}/cotizacion?moneda=USD` | Cotización (SOAP Divisas) | 200, 400, 404, 503 |
| `POST /api/v1/reservas/{id}/pago` | Pagar (Divisas + Pagos) | 200, 400, 409, 422, 503 |
| `POST /api/v1/reservas/{id}/factura` | Facturar (Pagos) | 200, 400, 409, 503 |
| `POST /api/v1/reservas/{id}/cancelacion` · `/llegada` · `/salida` | Ciclo de vida | 200, 404, 409 |

## Uso de inteligencia artificial
_(declarar herramienta y para qué se usó; cada integrante debe poder explicar y modificar cualquier parte del código)_
