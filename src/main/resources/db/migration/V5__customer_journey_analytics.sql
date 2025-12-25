-- customer journey analytics:
-- - add product presentation fields (description/imageUrl/tags)
-- - add customer_event table for audit/events

SET @db := DATABASE();

-- product.description
SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'product' AND COLUMN_NAME = 'description'
);
SET @sql := IF(@col_exists = 0, 'ALTER TABLE `product` ADD COLUMN `description` TEXT NULL', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- product.image_url
SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'product' AND COLUMN_NAME = 'image_url'
);
SET @sql := IF(@col_exists = 0, 'ALTER TABLE `product` ADD COLUMN `image_url` VARCHAR(500) NULL', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- product.tags_json
SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'product' AND COLUMN_NAME = 'tags_json'
);
SET @sql := IF(@col_exists = 0, 'ALTER TABLE `product` ADD COLUMN `tags_json` TEXT NULL', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS `customer_event` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `event_type` VARCHAR(64) NOT NULL,
  `product_id` BIGINT NULL,
  `order_no` VARCHAR(64) NULL,
  `payment_no` VARCHAR(64) NULL,
  `quantity` INT NULL,
  `meta_json` TEXT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_customer_event_type_order` (`event_type`, `order_no`),
  UNIQUE KEY `uk_customer_event_type_payment` (`event_type`, `payment_no`),
  KEY `idx_customer_event_user_created` (`user_id`, `created_at`, `id`),
  KEY `idx_customer_event_type_created` (`event_type`, `created_at`, `id`),
  KEY `idx_customer_event_order_no` (`order_no`),
  CONSTRAINT `fk_customer_event_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

