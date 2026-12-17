package com.devsu.hackerearth.backend.account.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.persistence.EntityNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.AccountStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.ClientSummaryDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialTransactionDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${CLIENT_SERVICE_URL:http://localhost:8001}")
    private String clientServiceUrl;

    public TransactionServiceImpl(TransactionRepository transactionRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDto> getAll() {
        // Get all transactions
        return transactionRepository.findAll()
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDto getById(Long id) {
        // Get transactions by id
        return toDto(findTransaction(id));
    }

    @Override
    public TransactionDto create(TransactionDto transactionDto) {
        // Create transaction
        if (transactionDto == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El cuerpo de la solicitud es obligatorio"
            );
        }

        Account account = findAccountByNumber(transactionDto.getAccountId());
        validateTransaction(transactionDto, account);

        Transaction transaction = new Transaction();
        transaction.setDate( transactionDto.getDate() != null ? transactionDto.getDate() : new Date());
        transaction.setType(normalizeType(transactionDto.getType()));
        transaction.setAmount(signedAmount(transactionDto.getType(), transactionDto.getAmount()));
        transaction.setAccountId(account.getNumber());

        Transaction savedTransaction = transactionRepository.save(transaction);

        recalculateBalances(account);

        return toDto(transactionRepository.findById(savedTransaction.getId()).orElseThrow(() -> new EntityNotFoundException("Transacción no encontrada")));
    }

    @Override
    public TransactionDto update(Long id, TransactionDto transactionDto) {
        // Update transaction
        Transaction transaction = findTransaction(id);
        Account account = findAccountByNumber(transaction.getAccountId());
        validateTransaction(transactionDto, account);

        transaction.setDate(transactionDto.getDate() != null ? transactionDto.getDate() : transaction.getDate());
        transaction.setType(normalizeType(transactionDto.getType()));
        transaction.setAmount(signedAmount(transactionDto.getType(), transactionDto.getAmount()));

        recalculateBalances(account);

        return toDto(transactionRepository.save(transaction));
    }

    @Override
    public TransactionDto partialUpdate(Long id, PartialTransactionDto partialTransactionDto) {
        // Partial update transaction
        if (partialTransactionDto == null || partialTransactionDto.getDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha es obligatoria");
        }

        Transaction transaction = findTransaction(id);
        Account account = findAccountByNumber(transaction.getAccountId());

        transaction.setDate(partialTransactionDto.getDate());
        recalculateBalances(account);

        return toDto(transactionRepository.save(transaction));
    }

    @Override
    public void deleteById(Long id) {
        // Delete transaction
        Transaction transaction = findTransaction(id);
        Account account = findAccountByNumber(transaction.getAccountId());

        transactionRepository.delete(transaction);
        recalculateBalances(account);
    }

    @Override
    @Transactional(readOnly = true)
    public BankStatementDto getAllByAccountClientIdAndDateBetween(Long clientId, Date dateTransactionStart, Date dateTransactionEnd) {

        if (clientId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientId es obligatorio");
        }

        if (dateTransactionStart == null || dateTransactionEnd == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rango de fechas es obligatorio");
        }

        if (dateTransactionStart.after(dateTransactionEnd)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rango de fechas es inválido");
        }

        Calendar endOfDay = Calendar.getInstance();
        endOfDay.setTime(dateTransactionEnd);
        endOfDay.set(Calendar.HOUR_OF_DAY, 23);
        endOfDay.set(Calendar.MINUTE, 59);
        endOfDay.set(Calendar.SECOND, 59);
        endOfDay.set(Calendar.MILLISECOND, 999);

        ClientSummaryDto client;
        try {
            client = restTemplate.getForObject(
                    clientServiceUrl + "/api/clients/" + clientId + "/summary",
                    ClientSummaryDto.class
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible obtener los datos del cliente",
                    exception
            );
        }

        if (client == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado");
        }

        List<Account> accounts = accountRepository.findByClientId(String.valueOf(clientId));
        BankStatementDto report = new BankStatementDto();
        report.setClientId(clientId);
        report.setClientName(client.getName());
        report.setAccounts(new java.util.LinkedHashMap<>());

        for (Account account : accounts) {
            List<Transaction> allTransactions = transactionRepository
                    .findByAccountIdOrderByIdAsc(account.getNumber());

            double currentBalance = allTransactions.isEmpty()
                    ? account.getInitialAmount()
                    : allTransactions.get(allTransactions.size() - 1).getBalance();

            List<Transaction> periodTransactions = transactionRepository
                    .findByAccountIdAndDateBetweenOrderByIdAsc(
                            account.getNumber(),
                            dateTransactionStart,
                            endOfDay.getTime()
                    );

            List<TransactionStatementDto> transactionDtos = periodTransactions.stream()
                    .map(transaction -> new TransactionStatementDto(
                            transaction.getDate(),
                            transaction.getType(),
                            transaction.getAmount(),
                            transaction.getBalance()
                    ))
                    .collect(Collectors.toList());

            AccountStatementDto accountStatement = new AccountStatementDto();
            accountStatement.setAccountType(account.getType());
            accountStatement.setInitialAmount(account.getInitialAmount());
            accountStatement.setActive(account.isActive());
            accountStatement.setCurrentBalance(currentBalance);
            accountStatement.setTransactions(transactionDtos);

            report.getAccounts().put(account.getNumber(), accountStatement);
        }

        return report;
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDto getLastByAccountId(Long accountId) {
        // If you need it
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Cuenta no encontrada"));

        Transaction transaction = transactionRepository
                .findTopByAccountIdOrderByDateDescIdDesc(account.getNumber())
                .orElseThrow(() -> new EntityNotFoundException("Transacción no encontrada para la cuenta: " + account.getNumber()));

        return toDto(transaction);
    }

    private Transaction findTransaction(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Transacción no encontrada"));
    }

    private Account findAccountByNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "accountId es obligatorio");
        }

        return accountRepository.findByNumber(accountNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuenta no encontrada"));
    }

    private void validateTransaction(TransactionDto transactionDto, Account account) {
        if (transactionDto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud es obligatorio");
        }

        if (!account.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cuenta está inactiva");
        }

        if (!"Deposit".equalsIgnoreCase(transactionDto.getType()) && !"Withdrawal".equalsIgnoreCase(transactionDto.getType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de transacción inválido");
        }

        if (!Double.isFinite(transactionDto.getAmount()) || transactionDto.getAmount() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto debe ser mayor que cero");
        }
    }

    private String normalizeType(String type) {
        return "Withdrawal".equalsIgnoreCase(type) ? "Withdrawal" : "Deposit";
    }

    private double signedAmount(String type, double amount) {
        return "Withdrawal".equalsIgnoreCase(type) ? -amount : amount;
    }

    private void recalculateBalances(Account account) {
        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByIdAsc(account.getNumber());

        double balance = account.getInitialAmount();

        for (Transaction transaction : transactions) {
            balance += transaction.getAmount();
            balance = Math.round(balance * 100.0) / 100.0;

            if (balance < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Saldo no disponible");
            }

            transaction.setBalance(balance);
        }

        transactionRepository.saveAll(transactions);
    }

    private TransactionDto toDto(Transaction transaction) {
        TransactionDto transactionDto = new TransactionDto();

        transactionDto.setId(transaction.getId());
        transactionDto.setDate(transaction.getDate());
        transactionDto.setType(transaction.getType());
        transactionDto.setAmount(transaction.getAmount());
        transactionDto.setBalance(transaction.getBalance());
        transactionDto.setAccountId(transaction.getAccountId());

        return transactionDto;
    }
}
