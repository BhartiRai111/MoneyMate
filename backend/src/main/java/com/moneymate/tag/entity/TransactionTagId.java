package com.moneymate.tag.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public record TransactionTagId(
        @Column(name = "transaction_id") Long transactionId,
        @Column(name = "tag_id") Long tagId) implements Serializable {
}
