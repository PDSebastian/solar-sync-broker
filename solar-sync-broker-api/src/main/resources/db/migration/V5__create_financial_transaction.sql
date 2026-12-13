CREATE TABLE financial_transaction (
                                       id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                       timestamp DATETIME(6),
                                       house_id BIGINT,
                                       transaction_type VARCHAR(255),
                                       amount_kwh DOUBLE NOT NULL,
                                       unit_price DOUBLE NOT NULL,
                                       total_value DOUBLE NOT NULL
);