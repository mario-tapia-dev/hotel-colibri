# Hotel Colibrí · Arquitectura Orientada a Servicios

Integrantes: _(completar)_

## Estructura
```
soap/   divisas_service.py (8001) · [pagos_service.py (8002) en el proyecto final]
api/    Spring Boot (8080) · wsdl en src/main/resources/wsdl/
docs/   documento de arquitectura, colección de Postman y evidencias
```

## Requisitos
Python 3.11 (spyne no funciona con 3.12+), Java 21, Maven (o `mvnw`), MySQL (proyecto final).

## 1. Servicio de divisas
```bash
cd soap
python3.11 -m venv venv && source venv/bin/activate   # Windows: venv\Scripts\activate
pip install -r requirements.txt
python divisas_service.py          # WSDL: http://localhost:8001/?wsdl
python probar_divisas.py           # prueba rápida de todos los casos
```

## 2. API REST
```bash
cd api
./mvnw spring-boot:run             # genera el cliente desde divisas.wsdl y arranca en :8080
```
Si el servicio de divisas cambia su WSDL: `curl "http://localhost:8001/?wsdl" -o api/src/main/resources/wsdl/divisas.wsdl`

Variables opcionales: `DIVISAS_URL` (por defecto `http://localhost:8001/`).

## Pruebas (curl o Postman)
```bash
curl http://localhost:8080/api/v1/divisas                                              # 200 MXN, USD, EUR, CAD
curl "http://localhost:8080/api/v1/divisas/cotizar?monto=5400&origen=MXN&destino=USD"  # 300.00
curl "http://localhost:8080/api/v1/divisas/cotizar?monto=5400&origen=MXN&destino=EUR"  # 257.14
curl "http://localhost:8080/api/v1/divisas/cotizar?monto=5400&origen=MXN&destino=CAD"  # 415.38
curl "http://localhost:8080/api/v1/divisas/cotizar?monto=5400&origen=MXN&destino=JPY"  # 400 ProblemDetail
curl "http://localhost:8080/api/v1/divisas/cotizar?monto=0&origen=MXN&destino=USD"     # 400 ProblemDetail
# detener el servicio de divisas y repetir cualquiera: 503 sin trazas
```

Prueba directa SOAP (sin la API):
```bash
curl -s http://localhost:8001/ -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: convertir' -d '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:d="http://hotelcolibri.mx/divisas"><soapenv:Body><d:convertir><d:monto>5400</d:monto><d:origen>MXN</d:origen><d:destino>USD</d:destino></d:convertir></soapenv:Body></soapenv:Envelope>'
```

## Uso de inteligencia artificial
_(declarar herramienta y para qué)_
