package cloudnativeguia.demo.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@Profile("kafka-local")
public class PuntosKafka {

    private static final Logger log = LoggerFactory.getLogger(PuntosKafka.class);
    private static final String TOPIC = "ecoinnova.puntos.acreditados";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public PuntosKafka(KafkaTemplate<String, String> kafkaTemplate,
                       ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publicar(Evento evento) {
        try {
            String mensaje = objectMapper.writeValueAsString(evento);
            kafkaTemplate.send(TOPIC, evento.solicitudId().toString(), mensaje)
                    .whenComplete((resultado, error) -> {
                        if (error != null) {
                            log.error("Error al publicar puntos en Kafka solicitudId={}",
                                    evento.solicitudId(), error);
                        } else {
                            log.info("Kafka puntos publicados solicitudId={} particion={} offset={}",
                                    evento.solicitudId(),
                                    resultado.getRecordMetadata().partition(),
                                    resultado.getRecordMetadata().offset());
                        }
                    });
        } catch (JsonProcessingException | org.apache.kafka.common.KafkaException
                 | org.springframework.kafka.KafkaException error) {
            log.error("Error al preparar o enviar la acreditación solicitudId={}",
                    evento.solicitudId(), error);
        }
    }

    @KafkaListener(topics = TOPIC, groupId = "ecoinnova-puntos-local")
    public void consumir(String mensaje) throws JsonProcessingException {
        Evento evento = objectMapper.readValue(mensaje, Evento.class);
        log.info("Kafka puntos consumidos solicitudId={} puntos={}",
                evento.solicitudId(), evento.puntos());
    }

    public record Evento(
            UUID solicitudId,
            String material,
            BigDecimal pesoKilos,
            BigDecimal puntos
    ) {}
}
