package com.devsu.hackerearth.backend.account.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {

    private Long id;
    private String number;
    private String type;
    private Double initialAmount;
    private boolean active;
    private String clientId;
    private Double balance;

    public AccountDto(
            Long id,
            String number,
            String type,
            Double initialAmount,
            boolean active,
            String clientId
    ) {
        this.id = id;
        this.number = number;
        this.type = type;
        this.initialAmount = initialAmount;
        this.active = active;
        this.clientId = clientId;
    }
}