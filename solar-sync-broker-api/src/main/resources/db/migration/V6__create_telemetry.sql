CREATE TABLE telemetry (
                           id BIGINT PRIMARY KEY AUTO_INCREMENT,
                           pv_power_kw DOUBLE NOT NULL,
                           load_power_kw DOUBLE NOT NULL,
                           grid_power_kw DOUBLE NOT NULL,
                           battery_soc_percent DOUBLE NOT NULL,
                           battery_power_kw DOUBLE NOT NULL,
                           local_date_time DATETIME(6) NOT NULL,
                           house_id BIGINT NOT NULL,
                           FOREIGN KEY (house_id) REFERENCES houses(id)
);
