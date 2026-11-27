"""Servicio SOAP de pagos y facturación · Hotel Colibrí.

Puerto 8002 · WSDL en http://localhost:8002/?wsdl
Requiere Python 3.11 (spyne no funciona con 3.12+). Datos en memoria.
"""
import re
import threading
from decimal import Decimal
from wsgiref.simple_server import make_server

from spyne import Application, ServiceBase, rpc, Unicode, Boolean, Decimal as XsDecimal, Fault
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

NAMESPACE = "http://hotelcolibri.mx/pagos"

MONEDAS = {"MXN", "USD", "EUR", "CAD"}
TOKEN_APROBADO = "tok_aprobada"
TOKENS_RECHAZADOS = {"tok_fondos_insuficientes", "tok_rechazada"}
RFC_RE = re.compile(r"^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$")

# --- Almacenamiento en memoria ------------------------------------------------
_lock = threading.Lock()
_pagos = {}      # folio -> {referencia, monto, moneda, estado, factura}
_facturas = {}   # folio factura -> {folioPago, rfc, razonSocial}
_seq = {"pago": 0, "factura": 0}


# --- Faults -------------------------------------------------------------------
def _fault(codigo, mensaje):
    """Crea una clase de Fault con su código (Client.<codigo>)."""
    def __init__(self, detalle=""):
        Fault.__init__(self, faultcode=f"Client.{codigo}",
                       faultstring=f"{mensaje}{': ' + str(detalle) if detalle != '' else ''}")
    return type(codigo, (Fault,), {"__init__": __init__})


MontoInvalido = _fault("MontoInvalido", "El monto debe ser mayor a cero")
MonedaNoSoportada = _fault("MonedaNoSoportada", "Moneda no soportada")
TokenInvalido = _fault("TokenInvalido", "Token de tarjeta inválido")
PagoRechazado = _fault("PagoRechazado", "Pago rechazado por la pasarela")
PagoDuplicado = _fault("PagoDuplicado", "La referencia ya tiene un pago aprobado")
PagoInexistente = _fault("PagoInexistente", "No existe el pago")
PagoYaReembolsado = _fault("PagoYaReembolsado", "El pago ya fue reembolsado")
PagoNoFacturable = _fault("PagoNoFacturable", "Solo se facturan pagos APROBADOS")
RfcInvalido = _fault("RfcInvalido", "RFC con formato inválido")
FacturaDuplicada = _fault("FacturaDuplicada", "El pago ya tiene una factura")


def _obtener_pago(folio):
    pago = _pagos.get((folio or "").strip())
    if pago is None:
        raise PagoInexistente(folio)
    return pago


# --- Servicio -----------------------------------------------------------------
class PagosService(ServiceBase):

    @rpc(Unicode(min_occurs=1, nillable=False),
         XsDecimal(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         _returns=Unicode,
         _throws=[MontoInvalido, MonedaNoSoportada, TokenInvalido, PagoRechazado, PagoDuplicado])
    def autorizarPago(ctx, referencia, monto, moneda, tokenTarjeta):
        if Decimal(monto) <= 0:
            raise MontoInvalido(monto)
        moneda = moneda.strip().upper()
        if moneda not in MONEDAS:
            raise MonedaNoSoportada(moneda)
        if tokenTarjeta in TOKENS_RECHAZADOS:
            raise PagoRechazado(tokenTarjeta)
        if tokenTarjeta != TOKEN_APROBADO:
            raise TokenInvalido(tokenTarjeta)
        with _lock:
            for pago in _pagos.values():
                if pago["referencia"] == referencia and pago["estado"] == "APROBADO":
                    raise PagoDuplicado(referencia)
            _seq["pago"] += 1
            folio = f"PAG-{_seq['pago']:06d}"
            _pagos[folio] = {"referencia": referencia, "monto": Decimal(monto),
                             "moneda": moneda, "estado": "APROBADO", "factura": None}
            return folio

    @rpc(Unicode(min_occurs=1, nillable=False), _returns=Unicode,
         _throws=[PagoInexistente])
    def consultarPago(ctx, folioPago):
        with _lock:
            return _obtener_pago(folioPago)["estado"]

    @rpc(Unicode(min_occurs=1, nillable=False), _returns=Boolean,
         _throws=[PagoInexistente, PagoYaReembolsado])
    def reembolsarPago(ctx, folioPago):
        with _lock:
            pago = _obtener_pago(folioPago)
            if pago["estado"] == "REEMBOLSADO":
                raise PagoYaReembolsado(folioPago)
            pago["estado"] = "REEMBOLSADO"
            return True

    @rpc(Unicode(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         _returns=Unicode,
         _throws=[PagoInexistente, PagoNoFacturable, RfcInvalido, FacturaDuplicada])
    def emitirFactura(ctx, folioPago, rfc, razonSocial):
        with _lock:
            pago = _obtener_pago(folioPago)
            if pago["estado"] != "APROBADO":
                raise PagoNoFacturable(folioPago)
            if not RFC_RE.match(rfc.strip().upper()):
                raise RfcInvalido(rfc)
            if pago["factura"] is not None:
                raise FacturaDuplicada(folioPago)
            _seq["factura"] += 1
            folio = f"FAC-{_seq['factura']:06d}"
            _facturas[folio] = {"folioPago": folioPago, "rfc": rfc.strip().upper(),
                                "razonSocial": razonSocial}
            pago["factura"] = folio
            return folio


application = Application(
    [PagosService],
    tns=NAMESPACE,
    name="Pagos",
    in_protocol=Soap11(validator="lxml"),
    out_protocol=Soap11(),
)
wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    server = make_server("0.0.0.0", 8002, wsgi_application)
    print("Servicio de pagos en http://localhost:8002/")
    print("WSDL en http://localhost:8002/?wsdl")
    server.serve_forever()
