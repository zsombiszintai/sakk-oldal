CREATE TABLE friends (
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    friend_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (owner_id, friend_id),
    CHECK (owner_id <> friend_id)
);
