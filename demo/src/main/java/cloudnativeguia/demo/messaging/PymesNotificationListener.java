package cloudnativeguia.demo.messaging;

import cloudnativeguia.demo.config.RabbitMQConfig;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class PymesNotificationListener {

    private static final Logger log =
            LoggerFactory.getLogger(PymesNotificationListener.class);

    private final ObjectMapper objectMapper;

    public PymesNotificationListener(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_PYMES, ackMode = "AUTO")
    public void recibirSolicitud(String mensaje) {
        JsonNode evento;

        try {
            evento = objectMapper.readTree(mensaje);
        } catch (JsonProcessingException error) {
            throw new AmqpRejectAndDontRequeueException(
                    "PYMEs recibió un mensaje con JSON inválido", error);
        }

        if (evento == null || !evento.isObject()) {
            throw new AmqpRejectAndDontRequeueException(
                    "PYMEs esperaba un objeto JSON");
        }

        String solicitudId = evento.path("solicitudId").asText("");
        if (solicitudId.isBlank()) {
            throw new AmqpRejectAndDontRequeueException(
                    "PYMEs recibió un evento sin solicitudId");
        }

        log.info("Evento recibido en PYMEs: solicitudId={}", solicitudId);
    }
}

