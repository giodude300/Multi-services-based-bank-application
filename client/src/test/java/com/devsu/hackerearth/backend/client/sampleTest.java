
package com.devsu.hackerearth.backend.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;
import com.devsu.hackerearth.backend.client.service.ClientServiceImpl;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class sampleTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @MockBean
    private RestTemplate accountServiceRestTemplate;

    private ClientRepository clientRepository;

    private PasswordEncoder passwordEncoder;

    private RestTemplate restTemplateMock;

    private ClientServiceImpl clientService;

    @BeforeEach
    void setUp() {
        clientRepository = Mockito.mock(ClientRepository.class);
        passwordEncoder = Mockito.mock(PasswordEncoder.class);
        restTemplateMock = Mockito.mock(RestTemplate.class);

        clientService = new ClientServiceImpl(clientRepository, passwordEncoder, restTemplateMock);
    }

    @Test
    void createClientDomainTest() {
        // Arrange
        Client client = new Client();
        client.setName("Name");
        client.setDni("1712345678");
        client.setPassword("Password");
        client.setGender("Gender");
        client.setAge(30);
        client.setAddress("Address");
        client.setPhone("9999999999");
        client.setActive(true);

        // Assert
        assertEquals("Name", client.getName());
        assertEquals("1712345678", client.getDni());
        assertEquals(30, client.getAge());
        assertTrue(client.isActive());
    }

    @Test
    void createClientIntegrationTest() throws Exception {
        // Arrange
        String dni = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        ClientDto newClient = new ClientDto(null, dni, "Name", "Password", "Gender", 30, "Address", "9999999999", true);

        // Act - Create
        ResponseEntity<ClientDto> createResponse = restTemplate.postForEntity("/api/clients", newClient, ClientDto.class);

        // Assert - Create
        assertEquals(HttpStatus.CREATED, createResponse.getStatusCode());
        assertNotNull(createResponse.getBody());

        Long clientId = createResponse.getBody().getId();
        assertNotNull(clientId);

        // Act - Get
        ResponseEntity<ClientDto> getResponse = restTemplate.getForEntity("/api/clients/" + clientId, ClientDto.class);

        // Assert - Get
        assertEquals(HttpStatus.OK, getResponse.getStatusCode());
        assertNotNull(getResponse.getBody());
        assertEquals(dni, getResponse.getBody().getDni());

        // Act - Update
        ClientDto updatedClient = new ClientDto(clientId, dni, "Updated Name", "Password", "Gender", 31, "New Address", "0999999999", true);

        ResponseEntity<ClientDto> updateResponse = restTemplate.exchange("/api/clients/" + clientId, HttpMethod.PUT, new HttpEntity<>(updatedClient), ClientDto.class);

        // Assert - Update
        assertEquals(HttpStatus.OK, updateResponse.getStatusCode());
        assertNotNull(updateResponse.getBody());
        assertEquals("Updated Name", updateResponse.getBody().getName());
        assertEquals(31, updateResponse.getBody().getAge());

        // Act - Partial update
        HttpClient httpClient = HttpClient.newHttpClient();

        HttpRequest patchRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/clients/" + clientId))
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"active\":false}"))
                .build();

        HttpResponse<String> patchResponse = httpClient.send(patchRequest, HttpResponse.BodyHandlers.ofString());

        // Assert - Partial update
        assertEquals(200, patchResponse.statusCode());

        ResponseEntity<ClientDto> verifyResponse = restTemplate.getForEntity("/api/clients/" + clientId, ClientDto.class);

        assertEquals(HttpStatus.OK, verifyResponse.getStatusCode());
        assertNotNull(verifyResponse.getBody());
        assertFalse(verifyResponse.getBody().isActive());

        when(accountServiceRestTemplate.getForObject(
                anyString(),
                eq(Boolean.class)
        )).thenReturn(false);

        ResponseEntity<Void> deleteResponse = restTemplate.exchange("/api/clients/" + clientId, HttpMethod.DELETE, HttpEntity.EMPTY, Void.class);

        // Assert - Delete
        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.getStatusCode());
    }

    @Test
    void createClientTest() {
        ClientDto clientDto = new ClientDto(null, "1712345678", "Name", "Password", "Gender", 30, "Address", "9999999999", true);

        Client savedClient = new Client();
        savedClient.setId(1L);
        savedClient.setDni(clientDto.getDni());
        savedClient.setName(clientDto.getName());
        savedClient.setPassword("encoded-password");
        savedClient.setGender(clientDto.getGender());
        savedClient.setAge(clientDto.getAge());
        savedClient.setAddress(clientDto.getAddress());
        savedClient.setPhone(clientDto.getPhone());
        savedClient.setActive(clientDto.isActive());

        when(clientRepository.existsByDni(clientDto.getDni())).thenReturn(false);
        when(passwordEncoder.encode(clientDto.getPassword())).thenReturn("encoded-password");
        when(clientRepository.save(any(Client.class))).thenReturn(savedClient);

        ClientDto response = clientService.create(clientDto);

        assertEquals(1L, response.getId());
        assertEquals(clientDto.getDni(), response.getDni());

        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void createClientWithExistingDniTest() {
        ClientDto clientDto = new ClientDto(null, "1712345678", "Name", "Password", "Gender", 30, "Address", "9999999999", true);

        when(clientRepository.existsByDni(clientDto.getDni())).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> clientService.create(clientDto));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("Ya existe un cliente con ese DNI", exception.getReason());
    }

    @Test
    void getClientNotFoundTest() {
        when(clientRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> clientService.getById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("Cliente no encontrado", exception.getReason());
    }
}
