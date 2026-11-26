package cloudnativeguia.demo.messaging;

import cloudnativeguia.demo.config.RabbitMQConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.ObjectProvider;
import cloudnativeguia.demo.persistence.AcreditacionPuntosRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class SolicitudConsumer {

    private static final Logger log = LoggerFactory.getLogger(SolicitudConsumer.class);

    private final ObjectReader lectorJson;
    private final AcreditacionPuntosRepository repositorio;
    private final ObjectProvider<PuntosKafka> puntosKafka;

    public SolicitudConsumer(
            ObjectMapper objectMapper,
            AcreditacionPuntosRepository repositorio,
            ObjectProvider<PuntosKafka> puntosKafka) {
        this.lectorJson = objectMapper.reader()
                .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.repositorio = repositorio;
        this.puntosKafka = puntosKafka;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PUNTOS, ackMode = "AUTO")
    public void procesarSolicitudReciclaje(String mensajeJson) {
        JsonNode evento;
        UUID solicitudId;

        try {
            evento = lectorJson.readTree(mensajeJson);

            if (evento == null || !evento.isObject()) {
                throw new IllegalArgumentException("Se esperaba un objeto JSON");
            }

            solicitudId = UUID.fromString(evento.path("solicitudId").asText());
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new AmqpRejectAndDontRequeueException(
                    "Evento de solicitud inválido", exception);
        }

        JsonNode materialJson = evento.path("material");
        JsonNode pesoJson = evento.path("pesoKilos");

        if (!materialJson.isTextual() || materialJson.textValue().isBlank()
                || !pesoJson.isNumber() || pesoJson.decimalValue().signum() <= 0) {
            throw new AmqpRejectAndDontRequeueException(
                    "La solicitud debe incluir un material y un peso positivo");
        }

        String material = materialJson.textValue().strip();
        BigDecimal pesoKilos = pesoJson.decimalValue();
        BigDecimal puntos = pesoKilos;

        int filasInsertadas = repositorio.insertarSiNoExiste(solicitudId, material, pesoKilos, puntos);

        if (filasInsertadas == 1) {
            log.info("Puntos acreditados solicitudId={} puntos={}", solicitudId, puntos);
            puntosKafka.ifAvailable(kafka -> kafka.publicar(
                    new PuntosKafka.Evento(solicitudId, material, pesoKilos, puntos)));
        } else {
            log.info("Acreditación ya registrada solicitudId={}", solicitudId);
        }
    }
}

