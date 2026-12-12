# Database schema (PostgreSQL)

## Relations
    users 1--N bookings N--1 events
    bookings 1--1 payments
    users 1--N audit_logs

## V1__core.sql
```sql
CREATE TABLE users (
  id            BIGSERIAL PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(255) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(10)  NOT NULL CHECK (role IN ('USER','ADMIN')),
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

CREATE TABLE events (
  id              BIGSERIAL PRIMARY KEY,
  event_code      VARCHAR(30)   NOT NULL UNIQUE,
  name            VARCHAR(150)  NOT NULL,
  venue           VARCHAR(150)  NOT NULL,
  category        VARCHAR(20)   NOT NULL
                  CHECK (category IN ('CONCERT','CONFERENCE','SPORTS','THEATRE')),
  starts_at       TIMESTAMPTZ   NOT NULL,
  price           NUMERIC(10,2) NOT NULL CHECK (price >= 0),
  seats_available INTEGER       NOT NULL CHECK (seats_available >= 0),
  created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_events_starts_at ON events (starts_at);
CREATE INDEX ix_events_category  ON events (category);

CREATE TABLE bookings (
  id           BIGSERIAL PRIMARY KEY,
  user_id      BIGINT        NOT NULL REFERENCES users(id),
  event_id     BIGINT        NOT NULL REFERENCES events(id),
  tickets      INTEGER       NOT NULL CHECK (tickets >= 1),
  total_price  NUMERIC(12,2) NOT NULL CHECK (total_price >= 0),
  status       VARCHAR(10)   NOT NULL CHECK (status IN ('CONFIRMED','CANCELLED')),
  booked_at    TIMESTAMPTZ   NOT NULL,
  cancelled_at TIMESTAMPTZ
);
CREATE INDEX ix_bookings_user  ON bookings (user_id);
CREATE INDEX ix_bookings_event ON bookings (event_id);

CREATE TABLE audit_logs (
  id          BIGSERIAL PRIMARY KEY,
  user_id     BIGINT      REFERENCES users(id),
  action      VARCHAR(40) NOT NULL,
  entity_type VARCHAR(20) NOT NULL,
  entity_id   BIGINT,
  request_id  VARCHAR(40),
  details     TEXT,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

## V2__payments.sql (module M10)
```sql
CREATE TABLE payments (
  id          BIGSERIAL PRIMARY KEY,
  booking_id  BIGINT        NOT NULL UNIQUE REFERENCES bookings(id),
  amount      NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
  status      VARCHAR(10)   NOT NULL CHECK (status IN ('SUCCESS','REFUNDED')),
  reference   VARCHAR(50)   NOT NULL UNIQUE,
  created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
  refunded_at TIMESTAMPTZ
);
```

## Rules
- Store event_code in uppercase so duplicates differing by case are rejected.
- A failed mock payment rolls back the booking. Record the failure in audit_logs in a separate transaction.
- Cancelling a paid booking marks the payment REFUNDED.
- Events with bookings cannot be deleted.
