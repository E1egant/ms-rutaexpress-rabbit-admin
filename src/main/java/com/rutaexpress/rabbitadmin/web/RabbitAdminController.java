package com.rutaexpress.rabbitadmin.web;

import com.rutaexpress.rabbitadmin.dto.BindingRequest;
import com.rutaexpress.rabbitadmin.dto.ExchangeRequest;
import com.rutaexpress.rabbitadmin.dto.Names;
import com.rutaexpress.rabbitadmin.dto.QueueInfoResponse;
import com.rutaexpress.rabbitadmin.dto.QueueRequest;
import com.rutaexpress.rabbitadmin.service.RabbitAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rabbit")
@Validated
public class RabbitAdminController {

    private final RabbitAdminService service;

    public RabbitAdminController(RabbitAdminService service) {
        this.service = service;
    }

    @PostMapping("/queues")
    @ResponseStatus(HttpStatus.CREATED)
    public QueueInfoResponse createQueue(@Valid @RequestBody QueueRequest request) {
        return service.createQueue(request);
    }

    @GetMapping("/queues")
    public List<QueueInfoResponse> listQueues() {
        return service.listQueues();
    }

    @GetMapping("/queues/{name}")
    public QueueInfoResponse getQueue(@PathVariable @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String name) {
        return service.queueInfo(name);
    }

    @DeleteMapping("/queues/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQueue(@PathVariable @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String name) {
        service.deleteQueue(name);
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    public void createExchange(@Valid @RequestBody ExchangeRequest request) {
        service.createExchange(request);
    }

    @DeleteMapping("/exchanges/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExchange(@PathVariable @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String name) {
        service.deleteExchange(name);
    }

    @PostMapping("/bindings")
    @ResponseStatus(HttpStatus.CREATED)
    public void createBinding(@Valid @RequestBody BindingRequest request) {
        service.createBinding(request);
    }

    @DeleteMapping("/bindings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBinding(
            @RequestParam @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String exchange,
            @RequestParam @Pattern(regexp = Names.REGEX, message = Names.MESSAGE) String queue,
            @RequestParam(required = false, defaultValue = "") @Size(max = 255, message = "routingKey admite hasta 255 caracteres") String routingKey) {
        service.deleteBinding(new BindingRequest(exchange, queue, routingKey));
    }
}
