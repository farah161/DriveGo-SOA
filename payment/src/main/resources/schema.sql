CREATE TABLE IF NOT EXISTS payment(id varchar(80) PRIMARY KEY,reservation_id varchar(80) UNIQUE NOT NULL,amount_cents bigint NOT NULL CHECK(amount_cents>0),status varchar(30) NOT NULL);
