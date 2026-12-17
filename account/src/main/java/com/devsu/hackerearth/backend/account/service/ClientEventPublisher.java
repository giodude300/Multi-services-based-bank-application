package com.devsu.hackerearth.backend.account.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.devsu.hackerearth.backend.account.model.dto.AccountCreatedEventDto;

@Service
public class ClientEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(ClientEventPublisher.class);

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${CLIENT_SERVICE_URL:http://localhost:8001}")
    private String clientServiceUrl;

    @Async
    public void publishAccountCreated(AccountCreatedEventDto event) {
        try {
            restTemplate.postForEntity(
                    clientServiceUrl + "/api/clients/events/account-created",
                    event,
                    Void.class
            );
        } catch (RestClientException exception) {
            logger.warn("No se pudo notificar al microservicio client sobre la cuenta {}", event.getAccountNumber(), exception);
        }
    }
}
