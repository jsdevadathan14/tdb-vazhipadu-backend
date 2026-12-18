-- Optional cap on how many of an offering can be performed per vazhipadu date. NULL = unlimited.
ALTER TABLE offering ADD COLUMN daily_limit INT;
ALTER TABLE offering ADD CONSTRAINT ck_offering_daily_limit_positive CHECK (daily_limit IS NULL OR daily_limit > 0);
