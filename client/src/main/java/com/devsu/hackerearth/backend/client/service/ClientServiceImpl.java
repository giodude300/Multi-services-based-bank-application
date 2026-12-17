package com.devsu.hackerearth.backend.client.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.model.dto.ClientSummaryDto;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;

@Service
@Transactional
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestTemplate restTemplate;

    @Value("${ACCOUNT_SERVICE_URL:http://localhost:8000}")
    private String accountServiceUrl;

    public ClientServiceImpl(ClientRepository clientRepository, PasswordEncoder passwordEncoder, RestTemplate restTemplate) {
        this.clientRepository = clientRepository; this.passwordEncoder = passwordEncoder; this.restTemplate = restTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientDto> getAll() {
        // Get all clients
        return clientRepository.findAll()
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDto getById(Long id) {
        // Get clients by id
        return toDto(findClient(id));
    }

    @Override
    public ClientDto create(ClientDto clientDto) {
        // Create client
        validateClient(clientDto, true);

        if (clientRepository.existsByDni(clientDto.getDni().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un cliente con ese DNI");
        }

        Client client = new Client();
        mapToEntity(clientDto, client, true);

        Client savedClient = clientRepository.save(client);

        return toDto(savedClient);
    }

    @Override
    public ClientDto update(ClientDto clientDto) {
        // Update client
        if (clientDto == null || clientDto.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id del cliente es obligatorio");
        }

        validateClient(clientDto, false);

        Client client = clientRepository.findById(clientDto.getId())
                .orElseGet(() -> clientRepository.findByDni(clientDto.getDni().trim())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Cliente no encontrado"
                        )));

        if (!client.getDni().equals(clientDto.getDni().trim())
                && clientRepository.existsByDni(clientDto.getDni().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un cliente con ese DNI");
        }

        mapToEntity(clientDto, client, false);
        Client updatedClient = clientRepository.save(client);

        return toDto(updatedClient != null ? updatedClient : client);
    }

    @Override
    public ClientDto partialUpdate(Long id, PartialClientDto partialClientDto) {
        // Partial update account
        if (partialClientDto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud es obligatorio");
        }

        Client client = findClient(id);
        client.setActive(partialClientDto.isActive());

        Client updatedClient = clientRepository.save(client);

        return toDto(updatedClient);
    }

    @Override
    public void deleteById(Long id) {
        // Delete client
        Client client = findClient(id);

        boolean hasAccounts;
        try {
            Boolean response = restTemplate.getForObject(
                    accountServiceUrl + "/api/accounts/clients/" + id + "/exists",
                    Boolean.class
            );
            hasAccounts = Boolean.TRUE.equals(response);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible verificar las cuentas asociadas al cliente",
                    exception
            );
        }

        if (hasAccounts) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el cliente porque tiene cuentas asociadas"
            );
        }

        clientRepository.delete(client);
    }

    @Override
    @Transactional(readOnly = true)
    public ClientSummaryDto getSummary(Long id) {
        Client client = findClient(id);
        return new ClientSummaryDto(client.getId(), client.getName());
    }

    private Client findClient(Long id) {
        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El id del cliente es obligatorio"
            );
        }

        return clientRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado"
                ));
    }

    private void validateClient(ClientDto clientDto, boolean passwordRequired) {
        if (clientDto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud es obligatorio");
        }

        if (clientDto.getDni() == null || clientDto.getDni().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El DNI es obligatorio");
        }

        if (clientDto.getName() == null || clientDto.getName().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre es obligatorio");
        }

        if (passwordRequired && (clientDto.getPassword() == null || clientDto.getPassword().trim().isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria");
        }

        if (clientDto.getAge() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La edad debe ser mayor que cero");
        }
    }

    private void mapToEntity(ClientDto clientDto, Client client, boolean creating) {
        client.setDni(clientDto.getDni().trim());
        client.setName(clientDto.getName().trim());

        if (clientDto.getPassword() != null && !clientDto.getPassword().trim().isEmpty()) {
            client.setPassword(passwordEncoder.encode(clientDto.getPassword()));
        } else if (creating) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria");
        }

        client.setGender(clientDto.getGender());
        client.setAge(clientDto.getAge());
        client.setAddress(clientDto.getAddress());
        client.setPhone(clientDto.getPhone());
        client.setActive(clientDto.isActive());
    }

    private ClientDto toDto(Client client) {
        return new ClientDto(
                client.getId(),
                client.getDni(),
                client.getName(),
                client.getPassword(),
                client.getGender(),
                client.getAge(),
                client.getAddress(),
                client.getPhone(),
                client.isActive()
        );
    }

}
