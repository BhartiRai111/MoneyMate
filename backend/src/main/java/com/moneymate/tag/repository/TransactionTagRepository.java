package com.moneymate.tag.repository;

import com.moneymate.tag.entity.TransactionTag;
import com.moneymate.tag.entity.TransactionTagId;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionTagRepository extends JpaRepository<TransactionTag, TransactionTagId> {

    @Query("select l from TransactionTag l where l.id.transactionId in :transactionIds")
    List<TransactionTag> findForTransactions(@Param("transactionIds") Collection<Long> transactionIds);

    @Query("select l.id.transactionId from TransactionTag l where l.id.tagId = :tagId")
    List<Long> findTransactionIds(@Param("tagId") Long tagId);

    /** Bulk delete runs at once, so new links with the same keys can be inserted straight after. */
    @Modifying
    @Query("delete from TransactionTag l where l.id.transactionId = :transactionId")
    void deleteForTransaction(@Param("transactionId") Long transactionId);

    @Query("select l.id.tagId, count(l) from TransactionTag l where l.id.tagId in :tagIds group by l.id.tagId")
    List<Object[]> countByTag(@Param("tagIds") Collection<Long> tagIds);
}
