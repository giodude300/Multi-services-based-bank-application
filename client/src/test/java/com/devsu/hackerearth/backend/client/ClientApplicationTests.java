package com.devsu.hackerearth.backend.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

import com.devsu.hackerearth.backend.client.repository.ClientRepository;
import com.devsu.hackerearth.backend.client.service.ClientServiceImpl;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private ClientServiceImpl clientService;

    @Test
    void createClientTest() {
        // Arrange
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

        // Act
        ClientDto response = clientService.create(clientDto);

        // Assert
        assertEquals(1L, response.getId());
        assertEquals(clientDto.getDni(), response.getDni());
        verify(clientRepository).save(any(Client.class));
    }

    @Test
    void createClientWithExistingDniTest() {
        // Arrange
        ClientDto clientDto = new ClientDto(null, "1712345678", "Name", "Password", "Gender", 30, "Address", "9999999999", true);
        when(clientRepository.existsByDni(clientDto.getDni())).thenReturn(true);

        // Act & Assert
        assertThrows(ResponseStatusException.class, () -> clientService.create(clientDto));
    }

    @Test
    void getClientNotFoundTest() {
        // Arrange
        when(clientRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(javax.persistence.EntityNotFoundException.class, () -> clientService.getById(99L));
    }
}
