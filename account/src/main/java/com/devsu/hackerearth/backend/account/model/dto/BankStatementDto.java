package com.devsu.hackerearth.backend.account.model.dto;

import java.util.Map;

import lombok.Data;

@Data
public class BankStatementDto {

    private Long clientId;
    private String clientName;
    private Map<String, AccountStatementDto> accounts;
}
