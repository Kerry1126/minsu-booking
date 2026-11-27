-- Daily time-slice stock for high-concurrency booking. One room has one unit
-- per calendar day; version enables compare-and-swap optimistic locking.
CREATE TABLE IF NOT EXISTS room_inventory (
    id BIGINT NOT NULL AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    inventory_date DATE NOT NULL,
    stock INT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_inventory_date (room_id, inventory_date),
    KEY idx_inventory_date_stock (inventory_date, stock)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
