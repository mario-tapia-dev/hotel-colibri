"""Servicio SOAP de divisas · Hotel Colibrí.

Puerto 8001 · WSDL en http://localhost:8001/?wsdl
Requiere Python 3.11 (spyne no funciona con 3.12+).
"""
from decimal import Decimal, ROUND_HALF_UP
from wsgiref.simple_server import make_server

from spyne import Application, ServiceBase, rpc, Unicode, Decimal as XsDecimal, Array, Fault
from spyne.protocol.soap import Soap11
from spyne.server.wsgi import WsgiApplication

NAMESPACE = "http://hotelcolibri.mx/divisas"

# Tasas fijas (ficticias): pesos mexicanos por 1 unidad de cada moneda.
TASAS = {
    "MXN": Decimal("1.00"),
    "USD": Decimal("18.00"),
    "EUR": Decimal("21.00"),
    "CAD": Decimal("13.00"),
}


class MonedaNoSoportada(Fault):
    def __init__(self, codigo):
        super().__init__(
            faultcode="Client.MonedaNoSoportada",
            faultstring=f"Moneda no soportada: {codigo}",
        )


class MontoInvalido(Fault):
    def __init__(self, monto):
        super().__init__(
            faultcode="Client.MontoInvalido",
            faultstring=f"El monto debe ser mayor a cero: {monto}",
        )


def _tasa(codigo):
    clave = (codigo or "").strip().upper()
    if clave not in TASAS:
        raise MonedaNoSoportada(codigo)
    return TASAS[clave]


class DivisasService(ServiceBase):

    @rpc(_returns=Array(Unicode), _throws=[])
    def listarMonedas(ctx):
        return list(TASAS.keys())

    @rpc(Unicode(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         _returns=XsDecimal(fraction_digits=6),
         _throws=[MonedaNoSoportada])
    def obtenerTipoCambio(ctx, origen, destino):
        tasa = _tasa(origen) / _tasa(destino)
        return tasa.quantize(Decimal("0.000001"), rounding=ROUND_HALF_UP)

    @rpc(XsDecimal(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         Unicode(min_occurs=1, nillable=False),
         _returns=XsDecimal(fraction_digits=2),
         _throws=[MonedaNoSoportada, MontoInvalido])
    def convertir(ctx, monto, origen, destino):
        t_origen = _tasa(origen)
        t_destino = _tasa(destino)
        if monto is None or Decimal(monto) <= 0:
            raise MontoInvalido(monto)
        resultado = Decimal(monto) * t_origen / t_destino
        return resultado.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


application = Application(
    [DivisasService],
    tns=NAMESPACE,
    name="Divisas",
    in_protocol=Soap11(validator="lxml"),
    out_protocol=Soap11(),
)
wsgi_application = WsgiApplication(application)

if __name__ == "__main__":
    server = make_server("0.0.0.0", 8001, wsgi_application)
    print("Servicio de divisas en http://localhost:8001/")
    print("WSDL en http://localhost:8001/?wsdl")
    server.serve_forever()
