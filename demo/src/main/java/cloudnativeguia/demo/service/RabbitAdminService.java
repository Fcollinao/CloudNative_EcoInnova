package cloudnativeguia.demo.service;

import cloudnativeguia.demo.dto.CreateQueueRequest;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RabbitAdminService {

    private final RabbitAdmin rabbitAdmin;

    public RabbitAdminService(RabbitAdmin rabbitAdmin) {
        this.rabbitAdmin = rabbitAdmin;
    }

    public void crearCola(CreateQueueRequest request) {
        rabbitAdmin.declareQueue(new Queue(request.getName(), request.isDurable()));
    }

    public boolean eliminarCola(String nombre) {
        return rabbitAdmin.deleteQueue(nombre);
    }

    public void crearExchange(String nombre, String tipo, boolean durable) {
        switch (tipo) {
            case "direct" -> rabbitAdmin.declareExchange(
                    new DirectExchange(nombre, durable, false));
            case "topic" -> rabbitAdmin.declareExchange(
                    new TopicExchange(nombre, durable, false));
            default -> throw new IllegalArgumentException("Tipo de exchange no admitido");
        }
    }

    public boolean eliminarExchange(String nombre) {
        return rabbitAdmin.deleteExchange(nombre);
    }

    public void crearBinding(String exchange, String cola, String routingKey) {
        rabbitAdmin.declareBinding(binding(exchange, cola, routingKey));
    }

    public void eliminarBinding(String exchange, String cola, String routingKey) {
        rabbitAdmin.removeBinding(binding(exchange, cola, routingKey));
    }

    private Binding binding(String exchange, String cola, String routingKey) {
        return new Binding(
                cola,
                Binding.DestinationType.QUEUE,
                exchange,
                routingKey,
                Map.of()
        );
    }
}
