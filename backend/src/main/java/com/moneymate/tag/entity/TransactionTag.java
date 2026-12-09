package com.moneymate.tag.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** One row of the many-to-many link between a transaction and a tag. */
@Entity
@Table(name = "transaction_tags")
public class TransactionTag {

    @EmbeddedId
    private TransactionTagId id;

    protected TransactionTag() {
    }

    public TransactionTag(Long transactionId, Long tagId) {
        this.id = new TransactionTagId(transactionId, tagId);
    }

    public TransactionTagId getId() { return id; }
}
