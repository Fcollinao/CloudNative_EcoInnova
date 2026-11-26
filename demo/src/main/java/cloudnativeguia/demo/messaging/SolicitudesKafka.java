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
public class SolicitudesKafka {

    private static final Logger log = LoggerFactory.getLogger(SolicitudesKafka.class);
    private static final String TOPIC = "ecoinnova.solicitudes.creadas";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public SolicitudesKafka(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publicar(Evento evento) {
        try {
            String clave = evento.solicitudId().toString();
            String mensaje = objectMapper.writeValueAsString(evento);

            kafkaTemplate.send(TOPIC, clave, mensaje)
                    .whenComplete((resultado, error) -> {
                        if (error != null) {
                            log.error("Error al publicar en Kafka solicitudId={}",
                                    evento.solicitudId(), error);
                            return;
                        }

                        var metadata = resultado.getRecordMetadata();
                        log.info("Kafka publicado solicitudId={} particion={} offset={}",
                                evento.solicitudId(), metadata.partition(), metadata.offset());
                    });
        } catch (JsonProcessingException | org.apache.kafka.common.KafkaException
                 | org.springframework.kafka.KafkaException error) {
            log.error("Error al preparar o enviar a Kafka solicitudId={}",
                    evento.solicitudId(), error);
        }
    }

    @KafkaListener(topics = TOPIC)
    public void consumir(String mensaje) throws JsonProcessingException {
        Evento evento = objectMapper.readValue(mensaje, Evento.class);
        log.info("Kafka consumido solicitudId={} material={} pesoKilos={}",
                evento.solicitudId(), evento.material(), evento.pesoKilos());
    }

    public record Evento(
            UUID solicitudId,
            String material,
            BigDecimal pesoKilos,
            String timestamp
    ) {}
}
