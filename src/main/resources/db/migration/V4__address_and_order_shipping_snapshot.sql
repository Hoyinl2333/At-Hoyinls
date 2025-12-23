CREATE TABLE IF NOT EXISTS `address` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `receiver_name` VARCHAR(64) NOT NULL,
  `receiver_phone` VARCHAR(32) NOT NULL,
  `province` VARCHAR(64) NOT NULL,
  `city` VARCHAR(64) NOT NULL,
  `district` VARCHAR(64) NOT NULL,
  `detail` VARCHAR(255) NOT NULL,
  `postal_code` VARCHAR(32) NULL,
  `is_default` TINYINT(1) NOT NULL DEFAULT 0,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_address_user` (`user_id`),
  KEY `idx_address_user_default` (`user_id`, `is_default`),
  CONSTRAINT `fk_address_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE `order`
  ADD COLUMN `address_id` BIGINT NULL AFTER `idempotency_key`,
  ADD COLUMN `shipping_receiver_name` VARCHAR(64) NULL AFTER `address_id`,
  ADD COLUMN `shipping_receiver_phone` VARCHAR(32) NULL AFTER `shipping_receiver_name`,
  ADD COLUMN `shipping_province` VARCHAR(64) NULL AFTER `shipping_receiver_phone`,
  ADD COLUMN `shipping_city` VARCHAR(64) NULL AFTER `shipping_province`,
  ADD COLUMN `shipping_district` VARCHAR(64) NULL AFTER `shipping_city`,
  ADD COLUMN `shipping_detail` VARCHAR(255) NULL AFTER `shipping_district`,
  ADD COLUMN `shipping_postal_code` VARCHAR(32) NULL AFTER `shipping_detail`,
  ADD COLUMN `remark` VARCHAR(200) NULL AFTER `shipping_postal_code`;

ALTER TABLE `order`
  ADD KEY `idx_order_user_address` (`user_id`, `address_id`);

