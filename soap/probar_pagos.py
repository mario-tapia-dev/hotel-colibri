# Prueba rápida del servicio de pagos (arrancarlo antes: python pagos_service.py)
from zeep import Client
from zeep.exceptions import Fault

s = Client("http://localhost:8002/?wsdl").service


def probar(titulo, fn, *args):
    try:
        print(f"{titulo:<45} -> {fn(*args)}")
    except Fault as e:
        print(f"{titulo:<45} -> FAULT {e.code.split(':')[-1]}")


probar("autorizar ok (RES-1)", s.autorizarPago, "RES-1", 300, "USD", "tok_aprobada")
probar("autorizar duplicado (RES-1)", s.autorizarPago, "RES-1", 300, "USD", "tok_aprobada")
probar("autorizar fondos insuficientes", s.autorizarPago, "RES-2", 300, "USD", "tok_fondos_insuficientes")
probar("autorizar rechazada", s.autorizarPago, "RES-2", 300, "USD", "tok_rechazada")
probar("autorizar token inválido", s.autorizarPago, "RES-2", 300, "USD", "xxx")
probar("autorizar moneda JPY", s.autorizarPago, "RES-2", 300, "JPY", "tok_aprobada")
probar("autorizar monto 0", s.autorizarPago, "RES-2", 0, "USD", "tok_aprobada")
probar("consultar PAG-000001", s.consultarPago, "PAG-000001")
probar("consultar inexistente", s.consultarPago, "PAG-999999")
probar("factura RFC inválido", s.emitirFactura, "PAG-000001", "ABC", "Ana Torres")
probar("factura ok", s.emitirFactura, "PAG-000001", "XAXX010101000", "Ana Torres")
probar("factura duplicada", s.emitirFactura, "PAG-000001", "XAXX010101000", "Ana Torres")
probar("reembolsar", s.reembolsarPago, "PAG-000001")
probar("consultar tras reembolso", s.consultarPago, "PAG-000001")
probar("reembolsar otra vez", s.reembolsarPago, "PAG-000001")
probar("facturar pago reembolsado", s.emitirFactura, "PAG-000001", "XAXX010101000", "Ana Torres")
probar("reembolsar inexistente", s.reembolsarPago, "PAG-999999")
probar("re-autorizar RES-1 tras reembolso", s.autorizarPago, "RES-1", 300, "USD", "tok_aprobada")
