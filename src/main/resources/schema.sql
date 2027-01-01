CREATE TABLE IF NOT EXISTS item (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(60) NOT NULL,
    category   VARCHAR(20) NOT NULL,
    colour     VARCHAR(30) NOT NULL,
    warmth     INT         NOT NULL CHECK (warmth BETWEEN 1 AND 5),
    waterproof BOOLEAN     NOT NULL,
    in_wash    BOOLEAN     NOT NULL DEFAULT FALSE,
    last_worn  DATE,
    photo      VARCHAR(60)
);
