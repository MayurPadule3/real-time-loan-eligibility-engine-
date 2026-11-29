-- Allow customers to register using email and password only.
-- Personal information can be completed later.

ALTER TABLE customers
    ALTER COLUMN first_name DROP NOT NULL;

ALTER TABLE customers
    ALTER COLUMN last_name DROP NOT NULL;

ALTER TABLE customers
    ALTER COLUMN phone_number DROP NOT NULL;