package com.devsu.hackerearth.backend.account.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.account.model.Transaction;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findTopByAccountIdOrderByDateDescIdDesc(Long accountId);
    List<Transaction> findByAccountIdAndDateBetween(Long accountId, Date startDate, Date endDate);
    List<Transaction> findByAccountIdAndDateBetweenOrderByIdAsc(Long accountId, Date startDate, Date endDate);
    List<Transaction> findByAccountIdOrderByDateAscIdAsc(Long accountId);
    List<Transaction> findByAccountIdOrderByIdAsc(Long accountId);
    boolean existsByAccountId(Long accountId);
    Optional<Transaction> findTopByAccountIdOrderByIdDesc(Long accountId);
}
