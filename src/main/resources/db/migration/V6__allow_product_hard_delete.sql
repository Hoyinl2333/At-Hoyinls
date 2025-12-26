-- Allow hard delete product while keeping order history (order_item has snapshots).
-- cart_item rows are deleted by application before deleting product.
ALTER TABLE `order_item` DROP FOREIGN KEY `fk_order_item_product`;

