-- IceVisuals Community v1.3. Apply to a Cloudflare D1 database.
-- Player identity must be verified before an API can write these records.
CREATE TABLE IF NOT EXISTS verified_players (
  player_uuid TEXT PRIMARY KEY NOT NULL,
  verified_at INTEGER NOT NULL,
  last_seen_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS cosmetic_presence (
  player_uuid TEXT PRIMARY KEY NOT NULL REFERENCES verified_players(player_uuid) ON DELETE CASCADE,
  server_hash TEXT NOT NULL,
  crown INTEGER NOT NULL DEFAULT 0 CHECK(crown IN (0,1)),
  wings INTEGER NOT NULL DEFAULT 0 CHECK(wings IN (0,1)),
  updated_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS cosmetic_presence_server_time ON cosmetic_presence(server_hash, updated_at);
