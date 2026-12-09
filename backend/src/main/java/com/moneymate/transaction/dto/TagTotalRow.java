package com.moneymate.transaction.dto;

import java.math.BigDecimal;

/** Read straight from a native query, so it is an interface: the getter names match the column aliases. */
public interface TagTotalRow {

    Long getTagId();

    String getCurrencyCode();

    BigDecimal getTotal();
}
