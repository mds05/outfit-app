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

CREATE TABLE IF NOT EXISTS suiting_colour (
    colour VARCHAR(30) PRIMARY KEY
);

CREATE TABLE IF NOT EXISTS colour_clash (
    first_colour  VARCHAR(30) NOT NULL,
    second_colour VARCHAR(30) NOT NULL,
    PRIMARY KEY (first_colour, second_colour)
);
