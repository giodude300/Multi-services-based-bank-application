package com.devsu.hackerearth.backend.account.service;

import java.util.Date;
import java.util.List;

import org.springframework.data.repository.query.Param;

import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialTransactionDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;

public interface TransactionService {

    public List<TransactionDto> getAll();
    public TransactionDto getById(Long id);
    public TransactionDto create(TransactionDto transactionDto);
    public TransactionDto update(Long id, TransactionDto transactionDto);
    public TransactionDto partialUpdate(Long id, PartialTransactionDto partialTransactionDto);
    public void deleteById(Long id);
    public List<BankStatementDto> getAllByAccountClientIdAndDateBetween(Long clientId, @Param("dateTransactionStart") Date dateTransactionStart, @Param("dateTransactionEnd") Date dateTransactionEnd);
    public TransactionDto getLastByAccountId(Long accountId);
}
