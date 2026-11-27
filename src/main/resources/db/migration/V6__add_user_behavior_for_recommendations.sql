-- Behavior events are the data foundation for personalized recommendations.
CREATE TABLE IF NOT EXISTS user_behavior (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    homestay_id BIGINT NOT NULL,
    behavior_type VARCHAR(20) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_behavior_user_time (user_id, create_time),
    KEY idx_behavior_homestay_type (homestay_id, behavior_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
