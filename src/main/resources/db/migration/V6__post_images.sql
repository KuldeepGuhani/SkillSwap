CREATE TABLE post_images (
    post_id bigint PRIMARY KEY REFERENCES posts ON DELETE CASCADE,
    image bytea NOT NULL,
    version varchar(36) NOT NULL
);
