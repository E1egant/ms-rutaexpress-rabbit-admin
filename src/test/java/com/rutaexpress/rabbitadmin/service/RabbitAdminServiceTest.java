package com.rutaexpress.rabbitadmin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rutaexpress.rabbitadmin.dto.BindingRequest;
import com.rutaexpress.rabbitadmin.dto.ExchangeRequest;
import com.rutaexpress.rabbitadmin.dto.QueueInfoResponse;
import com.rutaexpress.rabbitadmin.dto.QueueRequest;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;

@ExtendWith(MockitoExtension.class)
class RabbitAdminServiceTest {

    @Mock
    AmqpAdmin admin;

    private RabbitAdminService service() {
        return new RabbitAdminService(admin, "cmd.dead.dlx", ".dlq", "http://localhost:1", "u", "p");
    }

    private Properties info(int messages, int consumers) {
        Properties p = new Properties();
        p.put(RabbitAdmin.QUEUE_MESSAGE_COUNT, messages);
        p.put(RabbitAdmin.QUEUE_CONSUMER_COUNT, consumers);
        return p;
    }

    @Test
    void crearColaConDlqDeclaraDlqBindingYArgumentosDeDeadLetter() {
        when(admin.getQueueProperties("q.demo")).thenReturn(info(0, 0));

        QueueInfoResponse response = service().createQueue(new QueueRequest("q.demo", null, true));

        ArgumentCaptor<Queue> queues = ArgumentCaptor.forClass(Queue.class);
        verify(admin, times(2)).declareQueue(queues.capture());
        Queue main = queues.getAllValues().get(1);
        assertThat(queues.getAllValues().get(0).getName()).isEqualTo("q.demo.dlq");
        assertThat(main.getName()).isEqualTo("q.demo");
        assertThat(main.isDurable()).isTrue();
        assertThat(main.getArguments()).containsEntry("x-dead-letter-exchange", "cmd.dead.dlx")
                .containsEntry("x-dead-letter-routing-key", "q.demo");
        verify(admin).declareBinding(any(Binding.class));
        assertThat(response.name()).isEqualTo("q.demo");
    }

    @Test
    void crearColaSinDlqDeclaraSoloLaCola() {
        when(admin.getQueueProperties("q.simple")).thenReturn(info(0, 0));

        service().createQueue(new QueueRequest("q.simple", false, false));

        ArgumentCaptor<Queue> queues = ArgumentCaptor.forClass(Queue.class);
        verify(admin).declareQueue(queues.capture());
        assertThat(queues.getValue().isDurable()).isFalse();
        assertThat(queues.getValue().getArguments()).doesNotContainKey("x-dead-letter-exchange");
        verify(admin, never()).declareBinding(any());
    }

    @Test
    void eliminarColaInexistenteLanzaNotFound() {
        when(admin.getQueueProperties("nada")).thenReturn(null);

        assertThatThrownBy(() -> service().deleteQueue("nada")).isInstanceOf(ResourceNotFoundException.class);
        verify(admin, never()).deleteQueue("nada");
    }

    @Test
    void eliminarColaExistenteLaBorra() {
        when(admin.getQueueProperties("q.demo")).thenReturn(info(0, 0));

        service().deleteQueue("q.demo");

        verify(admin).deleteQueue("q.demo");
    }

    @Test
    void crearExchangeTopicDeclaraElTipoPedido() {
        service().createExchange(new ExchangeRequest("ex.demo", "topic", null));

        ArgumentCaptor<Exchange> captor = ArgumentCaptor.forClass(Exchange.class);
        verify(admin).declareExchange(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("topic");
        assertThat(captor.getValue().isDurable()).isTrue();
    }

    @Test
    void eliminarExchangeInexistenteLanzaNotFound() {
        when(admin.deleteExchange("nada")).thenReturn(false);

        assertThatThrownBy(() -> service().deleteExchange("nada")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void crearBindingRequiereQueLaColaExista() {
        when(admin.getQueueProperties("q.nada")).thenReturn(null);

        assertThatThrownBy(() -> service().createBinding(new BindingRequest("ex", "q.nada", "k")))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(admin, never()).declareBinding(any());
    }

    @Test
    void crearBindingDeclaraExchangeColaYRoutingKey() {
        when(admin.getQueueProperties("q.demo")).thenReturn(info(0, 0));

        service().createBinding(new BindingRequest("ex.demo", "q.demo", "demo.key"));

        ArgumentCaptor<Binding> captor = ArgumentCaptor.forClass(Binding.class);
        verify(admin).declareBinding(captor.capture());
        assertThat(captor.getValue().getExchange()).isEqualTo("ex.demo");
        assertThat(captor.getValue().getDestination()).isEqualTo("q.demo");
        assertThat(captor.getValue().getRoutingKey()).isEqualTo("demo.key");
    }
}
