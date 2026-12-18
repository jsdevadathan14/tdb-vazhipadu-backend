-- Counter searches are always scoped to one temple and page newest-first by id, so every index
-- leads with temple_id and ends with id: the filter narrows the range and the index already holds
-- the keyset order, so a page is a short index range read rather than a table scan.

-- Orders for a date, optionally narrowed by status (the most common counter view).
CREATE INDEX idx_orders_temple_date_status_id ON orders (temple_id, vazhipadu_date, status, id);

-- All orders of one devotee (phone is stored normalised to 10 digits).
CREATE INDEX idx_orders_temple_phone_id ON orders (temple_id, phone, id);

-- Orders in a status across dates (e.g. all cancelled orders).
CREATE INDEX idx_orders_temple_status_id ON orders (temple_id, status, id);

-- Unfiltered listing of a temple's orders.
CREATE INDEX idx_orders_temple_id ON orders (temple_id, id);
