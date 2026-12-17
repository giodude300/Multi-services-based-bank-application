package com.devsu.hackerearth.backend.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;
import com.devsu.hackerearth.backend.account.service.TransactionServiceImpl;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    @Test
    void createDepositUpdatesBalanceTest() {
        // Arrange
        Account account = new Account();
        account.setNumber("1234567890");
        account.setInitialAmount(1000);
        account.setActive(true);

        TransactionDto transactionDto = new TransactionDto( null, null, "Deposit", 200, 0, "1234567890");

        when(accountRepository.findByNumber("1234567890")).thenReturn(Optional.of(account));

        AtomicReference<Transaction> savedTransaction = new AtomicReference<>();

        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction transaction = invocation.getArgument(0);
                    transaction.setId(1L);
                    savedTransaction.set(transaction);
                    return transaction;
                });

        when(transactionRepository.findByAccountIdOrderByIdAsc("1234567890"))
                .thenAnswer(invocation ->
                        Collections.singletonList(savedTransaction.get())
                );

        when(transactionRepository.findById(1L))
                .thenAnswer(invocation ->
                        Optional.of(savedTransaction.get())
                );

        // Act
        TransactionDto response = transactionService.create(transactionDto);

        // Assert
        assertEquals(1200.0, response.getBalance(), 0.001);
        assertEquals(200.0, response.getAmount(), 0.001);
        assertEquals("Deposit", response.getType());
    }

    @Test
    void createWithdrawalWithoutBalanceTest() {
        // Arrange
        Account account = new Account();
        account.setNumber("1234567890");
        account.setInitialAmount(100);
        account.setActive(true);

        TransactionDto transactionDto = new TransactionDto(null, null, "Withdrawal", 200, 0, "1234567890");

        when(accountRepository.findByNumber("1234567890"))
                .thenReturn(Optional.of(account));

        AtomicReference<Transaction> savedTransaction = new AtomicReference<>();

        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction transaction = invocation.getArgument(0);
                    transaction.setId(1L);
                    savedTransaction.set(transaction);
                    return transaction;
                });

        when(transactionRepository.findByAccountIdOrderByIdAsc("1234567890"))
                .thenAnswer(invocation ->
                        Collections.singletonList(savedTransaction.get())
                );

        // Act & Assert
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create(transactionDto)
        );

        assertEquals("Saldo no disponible", exception.getReason());
    }
}
