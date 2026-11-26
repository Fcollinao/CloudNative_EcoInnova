package cloudnativeguia.demo.controller;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@RestController
@Profile("kafka-local")
@RequestMapping("/api/admin/kafka/topics")
public class KafkaAdminController {

    private static final String TOPIC = "ecoinnova.admin.prueba";
    private static final String RETENCION_INICIAL = "86400000";
    private static final String RETENCION_ACTUALIZADA = "172800000";

    private final KafkaAdmin kafkaAdmin;

    public KafkaAdminController(KafkaAdmin kafkaAdmin) {
        this.kafkaAdmin = kafkaAdmin;
    }

    @GetMapping
    public Set<String> listar() {
        return ejecutar(admin -> admin.listTopics().names()
                .get(10, TimeUnit.SECONDS));
    }

    @PostMapping("/prueba")
    public ResponseEntity<Map<String, String>> crearPrueba() {
        NewTopic topic = new NewTopic(TOPIC, 3, (short) 3)
                .configs(Map.of(TopicConfig.RETENTION_MS_CONFIG, RETENCION_INICIAL));

        ejecutar(admin -> admin.createTopics(List.of(topic)).all()
                .get(10, TimeUnit.SECONDS));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("topic", TOPIC, "retention.ms", RETENCION_INICIAL));
    }

    @PatchMapping("/prueba")
    public Map<String, String> actualizarPrueba() {
        ConfigResource recurso = new ConfigResource(ConfigResource.Type.TOPIC, TOPIC);
        ConfigEntry retencion = new ConfigEntry(
                TopicConfig.RETENTION_MS_CONFIG, RETENCION_ACTUALIZADA);
        AlterConfigOp cambio = new AlterConfigOp(retencion, AlterConfigOp.OpType.SET);

        ejecutar(admin -> admin.incrementalAlterConfigs(Map.of(recurso, List.of(cambio)))
                .all().get(10, TimeUnit.SECONDS));

        return Map.of("topic", TOPIC, "retention.ms", RETENCION_ACTUALIZADA);
    }

    @DeleteMapping("/prueba")
    public ResponseEntity<Void> eliminarPrueba() {
        ejecutar(admin -> admin.deleteTopics(List.of(TOPIC)).all()
                .get(10, TimeUnit.SECONDS));

        return ResponseEntity.noContent().build();
    }

    private <T> T ejecutar(Operacion<T> operacion) {
        Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties());

        try {
            return operacion.ejecutar(admin);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Operación de Kafka interrumpida", exception);
        } catch (TimeoutException exception) {
            throw new ResponseStatusException(
                    HttpStatus.GATEWAY_TIMEOUT, "Kafka no respondió a tiempo", exception);
        } catch (ExecutionException exception) {
            Throwable causa = exception.getCause();

            if (causa instanceof TopicExistsException) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "El topic de prueba ya existe", causa);
            }
            if (causa instanceof UnknownTopicOrPartitionException) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El topic de prueba no existe", causa);
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Kafka rechazó la operación", causa);
        } finally {
            admin.close(Duration.ofSeconds(1));
        }
    }

    @FunctionalInterface
    private interface Operacion<T> {
        T ejecutar(Admin admin)
                throws InterruptedException, ExecutionException, TimeoutException;
    }
}