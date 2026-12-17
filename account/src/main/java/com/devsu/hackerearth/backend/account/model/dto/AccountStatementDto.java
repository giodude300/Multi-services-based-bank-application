package com.devsu.hackerearth.backend.account.model.dto;

import java.util.List;

import lombok.Data;

@Data
public class AccountStatementDto {

    private String accountType;
    private double initialAmount;
    private boolean active;
    private double currentBalance;
    private List<TransactionStatementDto> transactions;
}
