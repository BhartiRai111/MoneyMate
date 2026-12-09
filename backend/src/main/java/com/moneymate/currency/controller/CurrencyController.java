package com.moneymate.currency.controller;

import com.moneymate.currency.dto.CurrencyResponse;
import com.moneymate.currency.dto.RateResponse;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.currency.service.ExchangeRateService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/currencies")
public class CurrencyController {

    private final CurrencyRepository currencyRepository;
    private final ExchangeRateService exchangeRateService;

    public CurrencyController(CurrencyRepository currencyRepository, ExchangeRateService exchangeRateService) {
        this.currencyRepository = currencyRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @GetMapping
    public List<CurrencyResponse> list() {
        return currencyRepository.findByActiveTrueOrderByCodeAsc().stream().map(CurrencyResponse::from).toList();
    }

    /** Latest rate per currency (rate_to_inr) with the time it was fetched. Needs login. */
    @GetMapping("/rates")
    public List<RateResponse> rates() {
        return exchangeRateService.latestFresh().stream().map(RateResponse::from).toList();
    }
}
