package mx.hotelcolibri.api.soap;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import jakarta.xml.bind.JAXBElement;
import mx.hotelcolibri.api.soap.divisas.Convertir;
import mx.hotelcolibri.api.soap.divisas.ConvertirResponse;
import mx.hotelcolibri.api.soap.divisas.ListarMonedas;
import mx.hotelcolibri.api.soap.divisas.ListarMonedasResponse;
import mx.hotelcolibri.api.soap.divisas.ObjectFactory;
import mx.hotelcolibri.api.soap.divisas.ObtenerTipoCambio;
import mx.hotelcolibri.api.soap.divisas.ObtenerTipoCambioResponse;

/**
 * Cliente del servicio SOAP de divisas, construido sobre las clases generadas
 * a partir de divisas.wsdl (no se arma XML a mano).
 */
public class DivisasSoapClient extends WebServiceGatewaySupport {

    private final ObjectFactory factory = new ObjectFactory();

    public List<String> listarMonedas() {
        ListarMonedasResponse res = call(factory.createListarMonedas(new ListarMonedas()), "listarMonedas");
        if (res.getListarMonedasResult() == null) {
            return List.of();
        }
        return res.getListarMonedasResult().getString();
    }

    public BigDecimal obtenerTipoCambio(String origen, String destino) {
        ObtenerTipoCambio req = new ObtenerTipoCambio();
        req.setOrigen(origen);
        req.setDestino(destino);
        ObtenerTipoCambioResponse res = call(factory.createObtenerTipoCambio(req), "obtenerTipoCambio");
        return res.getObtenerTipoCambioResult();
    }

    public BigDecimal convertir(BigDecimal monto, String origen, String destino) {
        Convertir req = new Convertir();
        req.setMonto(monto);
        req.setOrigen(origen);
        req.setDestino(destino);
        ConvertirResponse res = call(factory.createConvertir(req), "convertir");
        return res.getConvertirResult();
    }

    // Los tipos del WSDL de Spyne no llevan @XmlRootElement: se envían y reciben en JAXBElement.
    @SuppressWarnings("unchecked")
    private <T> T call(JAXBElement<?> request, String soapAction) {
        JAXBElement<T> response = (JAXBElement<T>) getWebServiceTemplate()
                .marshalSendAndReceive(request, new SoapActionCallback(soapAction));
        return response.getValue();
    }
}
