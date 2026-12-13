CREATE TABLE houses (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        name VARCHAR(100) NOT NULL,
                        pv_peak_power_kw DOUBLE NOT NULL,
                        max_import_power_kw DOUBLE NOT NULL,
                        max_export_power_kw DOUBLE NOT NULL,
                        battery_id BIGINT,
                        enabled BOOLEAN NOT NULL DEFAULT TRUE,
                        owner_id BIGINT NOT NULL,
                        FOREIGN KEY (owner_id) REFERENCES users(id)
);