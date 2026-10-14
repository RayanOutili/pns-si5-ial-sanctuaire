-- les messages reçus par la surveillance qu'elle n'a pas pu lire gardés avec la raison
CREATE TABLE monitoring.rejected_message (
    id          BIGSERIAL   PRIMARY KEY,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    topic       TEXT        NOT NULL,
    payload     TEXT        NOT NULL,
    reason      TEXT        NOT NULL
);

CREATE INDEX rejected_message_received ON monitoring.rejected_message (received_at DESC);
