from zeep import Client
from zeep.exceptions import Fault
c = Client("http://localhost:8001/?wsdl"); s = c.service
print(s.listarMonedas())
for d in ("USD","EUR","CAD"): print(d, s.convertir(5400, "MXN", d))
print("tc", s.obtenerTipoCambio("USD","MXN"), s.obtenerTipoCambio("MXN","USD"))
for args in ((5400,"MXN","JPY"),(0,"MXN","USD"),(-5,"MXN","USD")):
    try: s.convertir(*args)
    except Fault as e: print(args, e.code, "|", e.message)
