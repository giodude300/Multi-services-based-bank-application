package com.devsu.hackerearth.backend.client.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsu.hackerearth.backend.client.model.dto.AccountCreatedEventDto;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.ClientSummaryDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.service.ClientService;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private static final Logger logger = LoggerFactory.getLogger(ClientController.class);

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public ResponseEntity<List<ClientDto>> getAll() {
        return ResponseEntity.ok(clientService.getAll());
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<ClientSummaryDto> getSummary(@PathVariable Long id) {
        ClientSummaryDto summary = clientService.getSummary(id);

        if (summary == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(summary);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClientDto> get(@PathVariable Long id) {
        ClientDto client = clientService.getById(id);

        if (client == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(client);
    }

    @PostMapping
    public ResponseEntity<ClientDto> create(@RequestBody ClientDto clientDto) {
        // api/clients
        // Create client
        return ResponseEntity.status(HttpStatus.CREATED).body(clientService.create(clientDto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClientDto> update(@PathVariable Long id, @RequestBody ClientDto clientDto) {
        // api/clients/{id}
        // Update client
        clientDto.setId(id);
        ClientDto updatedClient = clientService.update(clientDto);
        if (updatedClient == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedClient);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ClientDto> partialUpdate(@PathVariable Long id, @RequestBody PartialClientDto partialClientDto) {
        ClientDto updatedClient = clientService.partialUpdate(id, partialClientDto);

        if (updatedClient == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedClient);
    }

    @PostMapping("/events/account-created")
    public ResponseEntity<Void> accountCreated(@RequestBody AccountCreatedEventDto event) {
        logger.info(
                "Cuenta {} creada para el cliente {}",
                event.getAccountNumber(),
                event.getClientId()
        );

        return ResponseEntity.accepted().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ClientDto client = clientService.getById(id);

        if (client == null) {
            return ResponseEntity.notFound().build();
        }

        clientService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
