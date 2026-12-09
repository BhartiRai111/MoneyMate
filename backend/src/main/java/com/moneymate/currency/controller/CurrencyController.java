package com.moneymate.currency.controller;

import com.moneymate.currency.dto.CurrencyResponse;
import com.moneymate.currency.repository.CurrencyRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/currencies")
public class CurrencyController {

    private final CurrencyRepository currencyRepository;

    public CurrencyController(CurrencyRepository currencyRepository) {
        this.currencyRepository = currencyRepository;
    }

    @GetMapping
    public List<CurrencyResponse> list() {
        return currencyRepository.findByActiveTrueOrderByCodeAsc().stream().map(CurrencyResponse::from).toList();
    }
}
