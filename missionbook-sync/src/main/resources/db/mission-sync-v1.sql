CREATE TABLE IF NOT EXISTS mission_sync_v1 (
    account_id varchar(128) COLLATE "C" NOT NULL,
    mission_id varchar(128) COLLATE "C" NOT NULL,
    revision bigint NOT NULL CHECK (revision > 0),
    payload jsonb CHECK (jsonb_typeof(payload) = 'object'),
    PRIMARY KEY (account_id, mission_id)
);
