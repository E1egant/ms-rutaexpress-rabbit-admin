package com.rutaexpress.rabbitadmin.service;

import com.rutaexpress.rabbitadmin.dto.BindingRequest;
import com.rutaexpress.rabbitadmin.dto.ExchangeRequest;
import com.rutaexpress.rabbitadmin.dto.QueueInfoResponse;
import com.rutaexpress.rabbitadmin.dto.QueueRequest;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Base64;

/**
 * Toda la lógica de administración de RabbitMQ: los controladores no conocen la librería AMQP.
 */
@Service
public class RabbitAdminService {

    private static final Logger log = LoggerFactory.getLogger(RabbitAdminService.class);

    private final AmqpAdmin admin;
    private final String deadLetterExchange;
    private final String dlqSuffix;
    private final RestClient management;

    public RabbitAdminService(AmqpAdmin admin,
            @Value("${rutaexpress.rabbit.dead-letter-exchange}") String deadLetterExchange,
            @Value("${rutaexpress.rabbit.dlq-suffix}") String dlqSuffix,
            @Value("${rutaexpress.rabbit.management-url}") String managementUrl,
            @Value("${spring.rabbitmq.username}") String user,
            @Value("${spring.rabbitmq.password}") String password) {
        this.admin = admin;
        this.deadLetterExchange = deadLetterExchange;
        this.dlqSuffix = dlqSuffix;
        String basic = Base64.getEncoder().encodeToString((user + ":" + password).getBytes());
        this.management = RestClient.builder().baseUrl(managementUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + basic).build();
    }

    /** Lista las colas del vhost por defecto usando la API de management de RabbitMQ. */
    public List<QueueInfoResponse> listQueues() {
        JsonNode queues = management.get().uri("/api/queues/{vhost}", "/").retrieve().body(JsonNode.class);
        List<QueueInfoResponse> result = new ArrayList<>();
        if (queues != null) {
            queues.forEach(q -> result.add(new QueueInfoResponse(q.path("name").asText(),
                    q.path("messages").asInt(0), q.path("consumers").asInt(0))));
        }
        return result;
    }

    public QueueInfoResponse createQueue(QueueRequest request) {
        QueueBuilder builder = request.isDurable()
                ? QueueBuilder.durable(request.name())
                : QueueBuilder.nonDurable(request.name());
        if (request.hasDeadLetter()) {
            String dlq = request.name() + dlqSuffix;
            admin.declareExchange(ExchangeBuilder.topicExchange(deadLetterExchange).durable(true).build());
            admin.declareQueue(QueueBuilder.durable(dlq).build());
            admin.declareBinding(new Binding(dlq, Binding.DestinationType.QUEUE, deadLetterExchange,
                    request.name(), null));
            builder.deadLetterExchange(deadLetterExchange).deadLetterRoutingKey(request.name());
        }
        admin.declareQueue(builder.build());
        log.info("Cola creada: {} (dlq={})", request.name(), request.hasDeadLetter());
        return queueInfo(request.name());
    }

    public QueueInfoResponse queueInfo(String name) {
        Properties props = admin.getQueueProperties(name);
        if (props == null) {
            throw new ResourceNotFoundException("La cola '" + name + "' no existe");
        }
        return new QueueInfoResponse(name,
                ((Number) props.get(RabbitAdmin.QUEUE_MESSAGE_COUNT)).intValue(),
                ((Number) props.get(RabbitAdmin.QUEUE_CONSUMER_COUNT)).intValue());
    }

    public void deleteQueue(String name) {
        requireQueue(name);
        admin.deleteQueue(name);
        log.info("Cola eliminada: {}", name);
    }

    public void createExchange(ExchangeRequest request) {
        ExchangeBuilder builder = switch (request.type()) {
            case "topic" -> ExchangeBuilder.topicExchange(request.name());
            case "fanout" -> ExchangeBuilder.fanoutExchange(request.name());
            default -> ExchangeBuilder.directExchange(request.name());
        };
        admin.declareExchange(builder.durable(request.isDurable()).build());
        log.info("Exchange creado: {} ({})", request.name(), request.type());
    }

    public void deleteExchange(String name) {
        if (!admin.deleteExchange(name)) {
            throw new ResourceNotFoundException("El exchange '" + name + "' no existe");
        }
        log.info("Exchange eliminado: {}", name);
    }

    public void createBinding(BindingRequest request) {
        requireQueue(request.queue());
        admin.declareBinding(toBinding(request));
        log.info("Binding creado: {} -> {} [{}]", request.exchange(), request.queue(), request.key());
    }

    public void deleteBinding(BindingRequest request) {
        requireQueue(request.queue());
        admin.removeBinding(toBinding(request));
        log.info("Binding eliminado: {} -> {} [{}]", request.exchange(), request.queue(), request.key());
    }

    private void requireQueue(String name) {
        if (admin.getQueueProperties(name) == null) {
            throw new ResourceNotFoundException("La cola '" + name + "' no existe");
        }
    }

    private Binding toBinding(BindingRequest request) {
        return new Binding(request.queue(), Binding.DestinationType.QUEUE, request.exchange(), request.key(), null);
    }
}
