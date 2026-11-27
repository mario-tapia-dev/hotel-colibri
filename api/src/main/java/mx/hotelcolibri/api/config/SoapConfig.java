package mx.hotelcolibri.api.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.support.WebServiceGatewaySupport;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

import mx.hotelcolibri.api.soap.DivisasSoapClient;
import mx.hotelcolibri.api.soap.PagosSoapClient;

@Configuration
public class SoapConfig {

    @Bean
    public Jaxb2Marshaller divisasMarshaller() {
        Jaxb2Marshaller m = new Jaxb2Marshaller();
        m.setContextPath("mx.hotelcolibri.api.soap.divisas");
        return m;
    }

    @Bean
    public Jaxb2Marshaller pagosMarshaller() {
        Jaxb2Marshaller m = new Jaxb2Marshaller();
        m.setContextPath("mx.hotelcolibri.api.soap.pagos");
        return m;
    }

    @Bean
    public DivisasSoapClient divisasSoapClient(
            @Qualifier("divisasMarshaller") Jaxb2Marshaller marshaller,
            @Value("${hotel.soap.divisas.url}") String url,
            @Value("${hotel.soap.connect-timeout-ms}") long connectMs,
            @Value("${hotel.soap.read-timeout-ms}") long readMs) {
        return configurar(new DivisasSoapClient(), marshaller, url, connectMs, readMs);
    }

    @Bean
    public PagosSoapClient pagosSoapClient(
            @Qualifier("pagosMarshaller") Jaxb2Marshaller marshaller,
            @Value("${hotel.soap.pagos.url}") String url,
            @Value("${hotel.soap.connect-timeout-ms}") long connectMs,
            @Value("${hotel.soap.read-timeout-ms}") long readMs) {
        return configurar(new PagosSoapClient(), marshaller, url, connectMs, readMs);
    }

    /** Timeouts: un servicio colgado debe terminar en 503, no bloquear la API. */
    private static <T extends WebServiceGatewaySupport> T configurar(
            T client, Jaxb2Marshaller marshaller, String url, long connectMs, long readMs) {
        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(Duration.ofMillis(connectMs));
        sender.setReadTimeout(Duration.ofMillis(readMs));
        client.setDefaultUri(url);
        client.setMarshaller(marshaller);
        client.setUnmarshaller(marshaller);
        client.setMessageSender(sender);
        return client;
    }
}
