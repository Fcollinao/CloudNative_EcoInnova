package cloudnativeguia.demo;

import cloudnativeguia.demo.config.RabbitMQConfig;
import cloudnativeguia.demo.messaging.SolicitudesKafka;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ReciclajeController {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<SolicitudesKafka> solicitudesKafka;

    public ReciclajeController(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            ObjectProvider<SolicitudesKafka> solicitudesKafka) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.solicitudesKafka = solicitudesKafka;
    }

    @GetMapping("/public/puntos")
    public List<Map<String, String>> obtenerPuntosPublicos() {
        return List.of(
                Map.of("nombre", "Punto Verde Central",
                        "tipo", "Plástico y Vidrio", "comuna", "Santiago"),
                Map.of("nombre", "Ecopunto Barrio Italia",
                        "tipo", "Cartón y Cartón para Bebidas", "comuna", "Providencia")
        );
    }

    @GetMapping("/pymes")
    public List<Map<String, String>> obtenerPymesSustentables() {
        return List.of(
                Map.of("nombre", "EcoDiseño Textil",
                        "rubro", "Ropa de algodón reciclado", "contacto", "contacto@ecodiseno.cl"),
                Map.of("nombre", "ReMuebles Chile",
                        "rubro", "Muebles con pallets y madera recuperada", "contacto", "ventas@remuebles.cl")
        );
    }

    @PostMapping("/solicitudes")
    public ResponseEntity<SolicitudAceptada> crearSolicitud(
            @RequestBody NuevaSolicitud solicitud, @AuthenticationPrincipal Jwt jwt) {
        if (solicitud.material() == null || solicitud.material().isBlank()
                || solicitud.pesoKilos() == null || solicitud.pesoKilos().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Indica un material y un peso mayor que cero.");
        }

        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        UUID solicitudId = UUID.randomUUID();
        SolicitudCreada evento = new SolicitudCreada(
                solicitudId,
                jwt.getSubject(),
                solicitud.material().strip(),
                solicitud.pesoKilos(),
                Instant.now().toString()
        );

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_EVENTS,
                    RabbitMQConfig.ROUTING_KEY_PUNTOS,
                    objectMapper.writeValueAsString(evento)
            );
        } catch (JsonProcessingException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo preparar el evento.", exception);
        } catch (AmqpException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el evento a RabbitMQ.", exception);
        }

        solicitudesKafka.ifAvailable(kafka -> kafka.publicar(new SolicitudesKafka.Evento(
                solicitudId, evento.material(), evento.pesoKilos(), evento.timestamp())));

        return ResponseEntity.accepted().body(new SolicitudAceptada(solicitudId));
    }

    public record NuevaSolicitud(String material, BigDecimal pesoKilos) {}

    public record SolicitudAceptada(UUID solicitudId) {}

    private record SolicitudCreada(
            UUID solicitudId,
            String usuarioId,
            String material,
            BigDecimal pesoKilos,
            String timestamp
    ) {}
}
