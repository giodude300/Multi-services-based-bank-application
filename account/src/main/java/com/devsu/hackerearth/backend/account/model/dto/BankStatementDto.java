package com.devsu.hackerearth.backend.account.model.dto;

import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BankStatementDto {

    private Date date;
    private String client;
    private String accountNumber;
    private String type;
    private double initialAmount;
    private boolean active;
    private String transaction;
    private double amount;
    private double balance;
}
