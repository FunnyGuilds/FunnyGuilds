CREATE TABLE users (
    id TEXT PRIMARY KEY NOT NULL,
    name TEXT NOT NULL,
    nameKey TEXT NOT NULL
);

CREATE INDEX idx_users_nameKey ON users(nameKey);
