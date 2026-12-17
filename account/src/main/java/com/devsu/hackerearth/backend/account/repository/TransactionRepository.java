package com.devsu.hackerearth.backend.account.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.account.model.Transaction;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findTopByAccountIdOrderByDateDescIdDesc(String accountId);
    List<Transaction> findByAccountIdAndDateBetween(String accountId, Date startDate, Date endDate);
    List<Transaction> findByAccountIdAndDateBetweenOrderByIdAsc(String accountId, Date startDate, Date endDate);
    List<Transaction> findByAccountIdOrderByDateAscIdAsc(String accountId);
    List<Transaction> findByAccountIdOrderByIdAsc(String accountId);
    boolean existsByAccountId(String accountId);
    Optional<Transaction> findTopByAccountIdOrderByIdDesc(String accountId);
}
