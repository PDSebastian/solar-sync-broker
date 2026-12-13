CREATE TABLE bateries (
    id                     BIGINT PRIMARY KEY AUTO_INCREMENT,
    soc_percent            DOUBLE NOT NULL,
    max_charge_power_kw    DOUBLE NOT NULL,
    max_discharge_power_kw DOUBLE NOT NULL,
    efficienty_percent     DOUBLE NOT NULL,
    house_id               BIGINT NOT NULL,
    CONSTRAINT uq_bateries_house UNIQUE (house_id),
    CONSTRAINT fk_bateries_house FOREIGN KEY (house_id) REFERENCES houses (id)
);

ALTER TABLE houses
    ADD CONSTRAINT fk_houses_battery
        FOREIGN KEY (battery_id) REFERENCES bateries (id);
