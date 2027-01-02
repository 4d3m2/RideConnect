-- One vehicle snapshot per journey. No independent availability or full flag.
CREATE TABLE trips (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES users(id),
    state text NOT NULL DEFAULT 'DRAFT'
        CHECK (state IN ('DRAFT', 'PUBLISHED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    terms_revision bigint NOT NULL DEFAULT 1 CHECK (terms_revision > 0),
    created_at timestamptz NOT NULL DEFAULT current_timestamp,
    updated_at timestamptz NOT NULL DEFAULT current_timestamp,
    published_at timestamptz,

    origin varchar(100) CHECK (origin <> '' AND origin !~ '^[[:space:]]|[[:space:]]$'),
    destination varchar(100) CHECK (destination <> '' AND destination !~ '^[[:space:]]|[[:space:]]$'),
    pickup varchar(255) CHECK (pickup ~ '[^[:space:]]'),
    dropoff varchar(255) CHECK (dropoff ~ '[^[:space:]]'),
    description varchar(200),
    vehicle_make varchar(100) CHECK (vehicle_make ~ '[^[:space:]]'),
    vehicle_model varchar(100) CHECK (vehicle_model ~ '[^[:space:]]'),
    vehicle_color varchar(100) CHECK (vehicle_color ~ '[^[:space:]]'),

    -- Unconstrained numeric checks the original value before any rounding to an integer.
    total_seats numeric CHECK (total_seats BETWEEN 2 AND 9 AND total_seats = trunc(total_seats)),
    offered_seats numeric CHECK (offered_seats BETWEEN 1 AND 8 AND offered_seats = trunc(offered_seats)),
    price_millimes numeric CHECK (price_millimes BETWEEN 0 AND 999999 AND price_millimes = trunc(price_millimes)),
    currency text CHECK (currency = 'TND'),
    departure_at timestamptz,
    arrival_at timestamptz,

    CONSTRAINT distinct_localities CHECK (lower(origin) <> lower(destination)),
    CONSTRAINT driver_seat CHECK (offered_seats < total_seats),
    CONSTRAINT price_currency CHECK ((price_millimes IS NULL) = (currency IS NULL)),
    CONSTRAINT departure_minute CHECK (isfinite(departure_at)
        AND extract(second FROM departure_at AT TIME ZONE 'Africa/Tunis') = 0),
    CONSTRAINT arrival_minute CHECK (isfinite(arrival_at)
        AND extract(second FROM arrival_at AT TIME ZONE 'Africa/Tunis') = 0),
    CONSTRAINT journey_order CHECK (arrival_at > departure_at),
    -- A discarded draft stays private. A cancelled listing retains its published terms.
    CONSTRAINT publication_state CHECK (
        (published_at IS NULL AND state IN ('DRAFT', 'CANCELLED')) OR
        (published_at IS NOT NULL AND state <> 'DRAFT' AND isfinite(published_at)
            AND published_at < departure_at
            AND origin IS NOT NULL AND destination IS NOT NULL
            AND pickup IS NOT NULL AND dropoff IS NOT NULL
            AND vehicle_make IS NOT NULL AND vehicle_model IS NOT NULL AND vehicle_color IS NOT NULL
            AND total_seats IS NOT NULL AND offered_seats IS NOT NULL AND price_millimes IS NOT NULL
            AND departure_at IS NOT NULL AND arrival_at IS NOT NULL))
);
CREATE INDEX trips_owner_schedule ON trips(owner_id, departure_at);
REVOKE ALL ON trips FROM PUBLIC;

CREATE FUNCTION preserve_trip_identity() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog AS $$
BEGIN
    RAISE EXCEPTION 'Trip identity and owner cannot change' USING ERRCODE = '23514';
END;
$$;
REVOKE ALL ON FUNCTION preserve_trip_identity() FROM PUBLIC;
CREATE TRIGGER immutable_trip_identity BEFORE UPDATE ON trips
FOR EACH ROW WHEN (OLD.id IS DISTINCT FROM NEW.id OR OLD.owner_id IS DISTINCT FROM NEW.owner_id)
EXECUTE FUNCTION preserve_trip_identity();
