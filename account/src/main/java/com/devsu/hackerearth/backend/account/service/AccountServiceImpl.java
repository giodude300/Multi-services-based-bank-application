package com.devsu.hackerearth.backend.account.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.devsu.hackerearth.backend.account.repository.TransactionRepository;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import javax.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.AccountCreatedEventDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ClientEventPublisher clientEventPublisher;

    public AccountServiceImpl(AccountRepository accountRepository, TransactionRepository transactionRepository, ClientEventPublisher clientEventPublisher) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.clientEventPublisher = clientEventPublisher;
    }

    @Override
    public List<AccountDto> getAll() {
        return accountRepository.findAll().stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    public AccountDto getById(Long id) {
        return toDto(findAccount(id));
    }

    @Override
    public AccountDto create(AccountDto accountDto) {
        validateAccount(accountDto);
        Account account = new Account();

        account.setNumber(generateAccountNumber());
        account.setType(accountDto.getType());
        account.setInitialAmount(accountDto.getInitialAmount());
        account.setActive(true);
        account.setClientId(accountDto.getClientId());

        Account savedAccount = accountRepository.save(account);
        clientEventPublisher.publishAccountCreated(new AccountCreatedEventDto(
                savedAccount.getNumber(),
                savedAccount.getType(),
                savedAccount.getClientId()
        ));

        return toDto(savedAccount);
    }

    @Override
    public AccountDto update(AccountDto accountDto) {
        if (accountDto == null || accountDto.getId() == null) {
            throw new IllegalArgumentException("Account ID is required");
        }

        Account account = accountRepository.findById(accountDto.getId())
        .orElseGet(() -> {
            if (accountDto.getNumber() == null
                    || accountDto.getNumber().trim().isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found with id: " + accountDto.getId()
                );
            }

            return accountRepository.findByNumber(accountDto.getNumber().trim())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Account not found with id: " + accountDto.getId()
                    ));
        });

        if (accountDto.getNumber() != null
                && !account.getNumber().equals(accountDto.getNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El número de cuenta no puede modificarse"
            );
        }

        if (accountDto.getClientId() != null
                && !account.getClientId().equals(accountDto.getClientId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El propietario de la cuenta no puede modificarse"
            );
        }

        if (accountDto.getType() != null) {
            account.setType(accountDto.getType());
        }

        if (accountDto.getInitialAmount() != null) {
            if (!Double.isFinite(accountDto.getInitialAmount())
                    || accountDto.getInitialAmount() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El saldo inicial debe ser un valor válido y no negativo"
                );
            }

            account.setInitialAmount(accountDto.getInitialAmount());
        }

        account.setActive(accountDto.isActive());

        Account updatedAccount = accountRepository.save(account);

        return toDto(updatedAccount != null ? updatedAccount : account);
    }

    @Override
    public AccountDto partialUpdate(Long id, PartialAccountDto partialAccountDto) {
        Account account = findAccount(id);

        if (partialAccountDto.getActive() != null) {
            account.setActive(partialAccountDto.getActive());
        }

        Account updatedAccount = accountRepository.save(account);

        return toDto(updatedAccount);
    }

    @Override
    public void deleteById(Long id) {
        Account account = findAccount(id);

        if (transactionRepository.existsByAccountId(account.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar la cuenta porque tiene movimientos registrados"
            );
        }
        accountRepository.delete(account);
    }

     @Override
    @Transactional(readOnly = true)
    public boolean existsByClientId(Long clientId) {
        return accountRepository.existsByClientId(clientId);
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new EntityNotFoundException( "Account not found with id: " + id));
    }

    private void validateAccount(AccountDto accountDto) {
        if (accountDto == null) {
            throw new IllegalArgumentException("Account data is required");
        }

        if (accountDto.getType() == null || accountDto.getType().trim().isEmpty()) {
            throw new IllegalArgumentException("Account type is required");
        }

        if (accountDto.getInitialAmount() == null
                || !Double.isFinite(accountDto.getInitialAmount())
                || accountDto.getInitialAmount() < 0) {
            throw new IllegalArgumentException("Initial amount must be a valid non-negative number");
        }

        if (accountDto.getClientId() == null) {
            throw new IllegalArgumentException("Client ID is required");
        }
    }

    private AccountDto toDto(Account account) {
        AccountDto dto = new AccountDto();

        dto.setId(account.getId());
        dto.setNumber(account.getNumber());
        dto.setType(account.getType());
        dto.setInitialAmount(account.getInitialAmount());
        dto.setActive(account.isActive());
        dto.setClientId(account.getClientId());

        Double balance = transactionRepository.findTopByAccountIdOrderByIdDesc(account.getId())
                .map(Transaction::getBalance)
                .orElse(account.getInitialAmount());

        dto.setBalance(balance);

        return dto;
    }

    private String generateAccountNumber() {
        String number;

        do {
            number = String.valueOf(
                    ThreadLocalRandom.current().nextLong(
                            1_000_000_000L,
                            10_000_000_000L
                    )
            );
        } while (accountRepository.existsByNumber(number));

        return number;
    }
}
