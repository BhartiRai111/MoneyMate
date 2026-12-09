-- MoneyMate V2: supported currencies and the fixed INR base rate.
-- Other rates are fetched by the exchange-rate job; this app never invents a rate.
INSERT INTO currencies (code, name, symbol, decimal_places) VALUES
    ('INR', 'Indian Rupee',      '₹',   2),
    ('USD', 'US Dollar',         '$',   2),
    ('EUR', 'Euro',              '€',   2),
    ('GBP', 'British Pound',     '£',   2),
    ('AED', 'UAE Dirham',        'AED', 2),
    ('CAD', 'Canadian Dollar',   'C$',  2),
    ('AUD', 'Australian Dollar', 'A$',  2),
    ('JPY', 'Japanese Yen',      '¥',   0);

INSERT INTO exchange_rates (currency_code, rate_to_inr, provider, fetched_at)
VALUES ('INR', 1, 'SYSTEM', now());
