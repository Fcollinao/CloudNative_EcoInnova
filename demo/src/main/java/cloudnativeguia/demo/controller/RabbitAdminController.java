package cloudnativeguia.demo.controller;

import cloudnativeguia.demo.dto.CreateQueueRequest;
import cloudnativeguia.demo.service.RabbitAdminService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class RabbitAdminController {

    private final RabbitAdminService adminService;

    public RabbitAdminController(RabbitAdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/queues")
    public ResponseEntity<String> crearCola(@RequestBody CreateQueueRequest request) {
        validarNombre(request.getName());
        adminService.crearCola(request);
        return ResponseEntity.ok("Cola '" + request.getName() + "' declarada.");
    }

    @DeleteMapping("/queues/{nombre}")
    public ResponseEntity<String> eliminarCola(@PathVariable String nombre) {
        validarNombre(nombre);
        if (!adminService.eliminarCola(nombre)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok("Cola '" + nombre + "' eliminada.");
    }

    @PostMapping("/exchanges")
    public ResponseEntity<String> crearExchange(@RequestBody ExchangeRequest request) {
        validarNombre(request.name());
        if (!"direct".equals(request.type()) && !"topic".equals(request.type())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de exchange debe ser direct o topic.");
        }

        boolean durable = request.durable() == null || request.durable();
        adminService.crearExchange(request.name(), request.type(), durable);
        return ResponseEntity.ok("Exchange '" + request.name() + "' declarado.");
    }

    @DeleteMapping("/exchanges/{nombre}")
    public ResponseEntity<String> eliminarExchange(@PathVariable String nombre) {
        validarNombre(nombre);
        if (!adminService.eliminarExchange(nombre)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok("Exchange '" + nombre + "' eliminado.");
    }

    @PostMapping("/bindings")
    public ResponseEntity<String> crearBinding(@RequestBody BindingRequest request) {
        validarBinding(request);
        adminService.crearBinding(request.exchange(), request.queue(), request.routingKey());
        return ResponseEntity.ok("Binding declarado.");
    }

    @DeleteMapping("/bindings")
    public ResponseEntity<Void> eliminarBinding(@RequestBody BindingRequest request) {
        validarBinding(request);
        adminService.eliminarBinding(request.exchange(), request.queue(), request.routingKey());
        return ResponseEntity.noContent().build();
    }

    private void validarBinding(BindingRequest request) {
        validarNombre(request.exchange());
        validarNombre(request.queue());
        if (request.routingKey() == null || request.routingKey().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La routing key es obligatoria.");
        }
    }

    private void validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nombre del recurso es obligatorio.");
        }
    }

    public record ExchangeRequest(String name, String type, Boolean durable) {}

    public record BindingRequest(String exchange, String queue, String routingKey) {}
}
