package cloudnativeguia.demo.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_PUNTOS = "puntos-asignacion.queue";
    public static final String QUEUE_PYMES = "pymes-notificacion.queue";
    public static final String QUEUE_DLQ = "ecoinnova.dlq";
    public static final String QUEUE_PYMES_DLQ = "pymes-notificacion.dlq";

    public static final String EXCHANGE_EVENTS = "ecoinnova.events.exchange";
    public static final String EXCHANGE_DLX = "ecoinnova.dlx.exchange";

    public static final String ROUTING_KEY_PUNTOS = "solicitud.reciclaje.creada";
    public static final String ROUTING_KEY_DLQ = "solicitud.error";
    public static final String ROUTING_KEY_PYMES_DLQ = "pymes.notificacion.error";

    @Bean
    public Queue puntosQueue() {
        return QueueBuilder.durable(QUEUE_PUNTOS)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", ROUTING_KEY_DLQ)
                .build();
    }

    @Bean
    public Queue pymesQueue() {
        return QueueBuilder.durable(QUEUE_PYMES).build();
    }

    @Bean
    public Queue dlqQueue() {
        return QueueBuilder.durable(QUEUE_DLQ).build();
    }

    @Bean
    public Queue pymesDlqQueue() {
        return QueueBuilder.durable(QUEUE_PYMES_DLQ).build();
    }

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(EXCHANGE_DLX, true, false);
    }

    @Bean
    public Binding puntosBinding(
            @Qualifier("puntosQueue") Queue puntosQueue,
            TopicExchange eventsExchange) {
        return BindingBuilder.bind(puntosQueue)
                .to(eventsExchange)
                .with(ROUTING_KEY_PUNTOS);
    }

    @Bean
    public Binding pymesBinding(
            @Qualifier("pymesQueue") Queue pymesQueue,
            TopicExchange eventsExchange) {
        return BindingBuilder.bind(pymesQueue)
                .to(eventsExchange)
                .with(ROUTING_KEY_PUNTOS);
    }

    @Bean
    public Binding dlqBinding(
            @Qualifier("dlqQueue") Queue dlqQueue,
            DirectExchange dlxExchange) {
        return BindingBuilder.bind(dlqQueue)
                .to(dlxExchange)
                .with(ROUTING_KEY_DLQ);
    }

    @Bean
    public Binding pymesDlqBinding(
            @Qualifier("pymesDlqQueue") Queue pymesDlqQueue,
            DirectExchange dlxExchange) {
        return BindingBuilder.bind(pymesDlqQueue)
                .to(dlxExchange)
                .with(ROUTING_KEY_PYMES_DLQ);
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }
    public static final String QUEUE_AUDITORIA = "solicitudes-auditoria.queue";
    public static final String QUEUE_AUDITORIA_DLQ = "solicitudes-auditoria.dlq";
    public static final String ROUTING_KEY_AUDITORIA_DLQ = "solicitudes.auditoria.error";

    @Bean
    public Queue auditoriaQueue() {
        return QueueBuilder.durable(QUEUE_AUDITORIA)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", ROUTING_KEY_AUDITORIA_DLQ)
                .build();
    }

    @Bean
    public Queue auditoriaDlqQueue() {
        return QueueBuilder.durable(QUEUE_AUDITORIA_DLQ).build();
    }

    @Bean
    public Binding auditoriaBinding(
            @Qualifier("auditoriaQueue") Queue auditoriaQueue,
            TopicExchange eventsExchange) {
        return BindingBuilder.bind(auditoriaQueue)
                .to(eventsExchange)
                .with(ROUTING_KEY_PUNTOS);
    }

    @Bean
    public Binding auditoriaDlqBinding(
            @Qualifier("auditoriaDlqQueue") Queue auditoriaDlqQueue,
            DirectExchange dlxExchange) {
        return BindingBuilder.bind(auditoriaDlqQueue)
                .to(dlxExchange)
                .with(ROUTING_KEY_AUDITORIA_DLQ);
    }
}

