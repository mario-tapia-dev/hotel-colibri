package mx.hotelcolibri.api.soap;

import java.math.BigDecimal;

import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.soap.client.core.SoapActionCallback;

import jakarta.xml.bind.JAXBElement;
import mx.hotelcolibri.api.soap.pagos.AutorizarPago;
import mx.hotelcolibri.api.soap.pagos.AutorizarPagoResponse;
import mx.hotelcolibri.api.soap.pagos.ConsultarPago;
import mx.hotelcolibri.api.soap.pagos.ConsultarPagoResponse;
import mx.hotelcolibri.api.soap.pagos.EmitirFactura;
import mx.hotelcolibri.api.soap.pagos.EmitirFacturaResponse;
import mx.hotelcolibri.api.soap.pagos.ObjectFactory;
import mx.hotelcolibri.api.soap.pagos.ReembolsarPago;

/** Cliente del servicio SOAP de pagos y facturación (clases generadas desde pagos.wsdl). */
public class PagosSoapClient extends WebServiceGatewaySupport {

    private final ObjectFactory factory = new ObjectFactory();

    /** @return folio del pago, p. ej. PAG-000001 */
    public String autorizarPago(String referencia, BigDecimal monto, String moneda, String tokenTarjeta) {
        AutorizarPago req = new AutorizarPago();
        req.setReferencia(referencia);
        req.setMonto(monto);
        req.setMoneda(moneda);
        req.setTokenTarjeta(tokenTarjeta);
        AutorizarPagoResponse res = call(factory.createAutorizarPago(req), "autorizarPago");
        return res.getAutorizarPagoResult();
    }

    /** @return APROBADO o REEMBOLSADO */
    public String consultarPago(String folioPago) {
        ConsultarPago req = new ConsultarPago();
        req.setFolioPago(folioPago);
        ConsultarPagoResponse res = call(factory.createConsultarPago(req), "consultarPago");
        return res.getConsultarPagoResult();
    }

    /** Si el reembolso falla, el servicio lanza un Fault (no devuelve false). */
    public void reembolsarPago(String folioPago) {
        ReembolsarPago req = new ReembolsarPago();
        req.setFolioPago(folioPago);
        call(factory.createReembolsarPago(req), "reembolsarPago");
    }

    /** @return folio de factura, p. ej. FAC-000001 */
    public String emitirFactura(String folioPago, String rfc, String razonSocial) {
        EmitirFactura req = new EmitirFactura();
        req.setFolioPago(folioPago);
        req.setRfc(rfc);
        req.setRazonSocial(razonSocial);
        EmitirFacturaResponse res = call(factory.createEmitirFactura(req), "emitirFactura");
        return res.getEmitirFacturaResult();
    }

    @SuppressWarnings("unchecked")
    private <T> T call(JAXBElement<?> request, String soapAction) {
        JAXBElement<T> response = (JAXBElement<T>) getWebServiceTemplate()
                .marshalSendAndReceive(request, new SoapActionCallback(soapAction));
        return response.getValue();
    }
}
