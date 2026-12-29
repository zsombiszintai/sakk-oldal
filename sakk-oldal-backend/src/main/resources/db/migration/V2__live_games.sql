ALTER TABLE users ADD COLUMN current_game_id BIGINT REFERENCES games(id);
ALTER TABLE games ADD COLUMN invite_code VARCHAR(10) UNIQUE;
ALTER TABLE games ADD COLUMN last_seen TIMESTAMP WITH TIME ZONE;
CREATE INDEX idx_waiting ON games(status, initial_time_ms, increment_ms, last_seen);

CREATE TABLE lobby_lock (id INTEGER PRIMARY KEY);
INSERT INTO lobby_lock VALUES (1);
