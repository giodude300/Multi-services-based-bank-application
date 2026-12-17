package com.devsu.hackerearth.backend.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import com.devsu.hackerearth.backend.account.controller.AccountController;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;
import com.devsu.hackerearth.backend.account.service.AccountService;
import com.devsu.hackerearth.backend.account.service.TransactionServiceImpl;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class sampleTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Test
    void createAccountIntegrationTest() throws Exception {
        AccountDto newAccount = new AccountDto(null, null, "ahorros", 1000.0, true, 1L);

        ResponseEntity<AccountDto> createResponse = restTemplate.postForEntity(
                "/api/accounts",
                newAccount,
                AccountDto.class
        );

        assertEquals(HttpStatus.CREATED, createResponse.getStatusCode());
        assertNotNull(createResponse.getBody());

        Long accountId = createResponse.getBody().getId();
        assertNotNull(accountId);

        ResponseEntity<AccountDto> getResponse = restTemplate.getForEntity(
                "/api/accounts/" + accountId,
                AccountDto.class
        );

        assertEquals(HttpStatus.OK, getResponse.getStatusCode());
        assertNotNull(getResponse.getBody());
        assertEquals("ahorros", getResponse.getBody().getType());

        AccountDto updatedAccount = new AccountDto(
                accountId,
                getResponse.getBody().getNumber(),
                "corriente",
                1000.0,
                true,
                1L
        );

        ResponseEntity<AccountDto> updateResponse = restTemplate.exchange(
                "/api/accounts/" + accountId,
                HttpMethod.PUT,
                new HttpEntity<>(updatedAccount),
                AccountDto.class
        );

        assertEquals(HttpStatus.OK, updateResponse.getStatusCode());
        assertNotNull(updateResponse.getBody());
        assertEquals("corriente", updateResponse.getBody().getType());

        HttpClient httpClient = HttpClient.newHttpClient();

        HttpRequest patchRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/accounts/" + accountId))
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"active\":false}"))
                .build();

        HttpResponse<String> patchResponse = httpClient.send(
                patchRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, patchResponse.statusCode());

        ResponseEntity<AccountDto> verifyResponse = restTemplate.getForEntity(
                "/api/accounts/" + accountId,
                AccountDto.class
        );

        assertEquals(HttpStatus.OK, verifyResponse.getStatusCode());
        assertNotNull(verifyResponse.getBody());
        assertEquals(false, verifyResponse.getBody().isActive());

        ResponseEntity<Void> deleteResponse = restTemplate.exchange(
                "/api/accounts/" + accountId,
                HttpMethod.DELETE,
                HttpEntity.EMPTY,
                Void.class
        );

        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.getStatusCode());
    }

    @Test
    void createAccountTest() {
        AccountService accountService = mock(AccountService.class);
        AccountController accountController = new AccountController(accountService);

        AccountDto newAccount = new AccountDto(null, null, "ahorros", 0.0, true, 1L);
        AccountDto createdAccount = new AccountDto(
                1L,
                "1234567890",
                "ahorros",
                0.0,
                true,
                1L
        );

        when(accountService.create(newAccount)).thenReturn(createdAccount);

        // Act
        ResponseEntity<AccountDto> response = accountController.create(newAccount);

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(createdAccount, response.getBody());

        verify(accountService).create(newAccount);
    }

    @Test
    void createDepositUpdatesBalanceTest() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        AccountRepository accountRepository = mock(AccountRepository.class);
        Account account = new Account();

        account.setId(1L);
        account.setNumber("1234567890");
        account.setType("ahorros");
        account.setInitialAmount(1000);
        account.setActive(true);

        TransactionDto transactionDto = new TransactionDto(
                null,
                null,
                "Deposit",
                200,
                0,
                1L
        );

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        AtomicReference<Transaction> savedTransaction = new AtomicReference<>();

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction transaction = invocation.getArgument(0);
            transaction.setId(1L);
            savedTransaction.set(transaction);
            return transaction;
        });

        when(transactionRepository.findByAccountIdOrderByIdAsc(1L)).thenAnswer(
                invocation -> Collections.singletonList(savedTransaction.get())
        );

        when(transactionRepository.findById(1L)).thenAnswer(
                invocation -> Optional.of(savedTransaction.get())
        );

        TransactionServiceImpl transactionService = new TransactionServiceImpl(
                transactionRepository,
                accountRepository
        );

        TransactionDto response = transactionService.create(transactionDto);

        assertEquals(1200.0, response.getBalance(), 0.001);
        assertEquals(200.0, response.getAmount(), 0.001);
        assertEquals("Deposit", response.getType());
    }

    @Test
    void createWithdrawalWithoutBalanceTest() {
        TransactionRepository transactionRepository = mock(TransactionRepository.class);
        AccountRepository accountRepository = mock(AccountRepository.class);
        Account account = new Account();

        account.setId(1L);
        account.setNumber("1234567890");
        account.setType("ahorros");
        account.setInitialAmount(100);
        account.setActive(true);

        TransactionDto transactionDto = new TransactionDto(
                null,
                null,
                "Withdrawal",
                200,
                0,
                1L
        );

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        AtomicReference<Transaction> savedTransaction = new AtomicReference<>();

        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction transaction = invocation.getArgument(0);
            transaction.setId(1L);
            savedTransaction.set(transaction);
            return transaction;
        });

        when(transactionRepository.findByAccountIdOrderByIdAsc(1L)).thenAnswer(
                invocation -> Collections.singletonList(savedTransaction.get())
        );

        TransactionServiceImpl transactionService = new TransactionServiceImpl(
                transactionRepository,
                accountRepository
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create(transactionDto)
        );

        assertEquals("Saldo no disponible", exception.getReason());
    }
}
