CREATE TABLE IF NOT EXISTS account (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(30)  NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS item (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id BIGINT      NOT NULL REFERENCES account,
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
    account_id BIGINT      NOT NULL REFERENCES account,
    colour     VARCHAR(30) NOT NULL,
    PRIMARY KEY (account_id, colour)
);

CREATE TABLE IF NOT EXISTS colour_clash (
    account_id    BIGINT      NOT NULL REFERENCES account,
    first_colour  VARCHAR(30) NOT NULL,
    second_colour VARCHAR(30) NOT NULL,
    PRIMARY KEY (account_id, first_colour, second_colour)
);
