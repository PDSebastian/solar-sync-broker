CREATE TABLE command_executions (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    house_id          BIGINT       NOT NULL,
    command_type      VARCHAR(255) NOT NULL,
    power_kw          DOUBLE       NOT NULL,
    status            VARCHAR(255) NOT NULL,
    failure_reason    VARCHAR(255),
    soc_after_percent DOUBLE,
    executed_by       VARCHAR(255) NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    CONSTRAINT fk_command_executions_house FOREIGN KEY (house_id) REFERENCES houses (id)
);
