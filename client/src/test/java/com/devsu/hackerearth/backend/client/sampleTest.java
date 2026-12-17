
package com.devsu.hackerearth.backend.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class sampleTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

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

        ResponseEntity<ClientDto> updateResponse = restTemplate.exchange(
                "/api/clients/" + clientId,
                HttpMethod.PUT,
                new HttpEntity<>(updatedClient),
                ClientDto.class
        );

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

        HttpResponse<String> patchResponse = httpClient.send(
                patchRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        // Assert - Partial update
        assertEquals(200, patchResponse.statusCode());

        // Verify partial update
        ResponseEntity<ClientDto> verifyResponse = restTemplate.getForEntity(
                "/api/clients/" + clientId,
                ClientDto.class
        );

        assertEquals(HttpStatus.OK, verifyResponse.getStatusCode());
        assertNotNull(verifyResponse.getBody());
        assertFalse(verifyResponse.getBody().isActive());

        // Act - Delete
        ResponseEntity<Void> deleteResponse = restTemplate.exchange(
                "/api/clients/" + clientId,
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Void.class
        );

        // Assert - Delete
        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.getStatusCode());
    }
}
