package com.devsu.hackerearth.backend.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.devsu.hackerearth.backend.account.controller.AccountController;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.service.AccountService;

@ExtendWith(MockitoExtension.class)
public class sampleTest {

    @Mock
    private AccountService accountService;

    @InjectMocks
    private AccountController accountController;

    @Test
    void createAccountTest() {
        // Arrange
        AccountDto newAccount = new AccountDto(null, null, "savings", 0.0, true, "1");
        AccountDto createdAccount = new AccountDto(1L, "1234567890", "savings", 0.0, true, "1");

        when(accountService.create(newAccount)).thenReturn(createdAccount);

        // Act
        ResponseEntity<AccountDto> response = accountController.create(newAccount);

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(createdAccount, response.getBody());
        verify(accountService).create(newAccount);
    }
}
