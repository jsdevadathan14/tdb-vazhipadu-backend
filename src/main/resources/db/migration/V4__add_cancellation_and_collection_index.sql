-- When staff cancelled the order; NULL while it is BOOKED.
ALTER TABLE orders ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE;

-- The daily collection report selects one temple's orders placed within an IST day, i.e. a
-- created_at range [day 00:00 IST, next day 00:00 IST) held as UTC instants.
CREATE INDEX idx_orders_temple_created_at ON orders (temple_id, created_at);
