ALTER TABLE posts ADD COLUMN language varchar(30) NOT NULL DEFAULT 'English';
CREATE TABLE user_languages (
    user_id bigint REFERENCES users ON DELETE CASCADE,
    language varchar(30) NOT NULL,
    PRIMARY KEY(user_id,language)
);
CREATE TABLE blocked_users (
    blocker bigint REFERENCES users ON DELETE CASCADE,
    blocked bigint REFERENCES users ON DELETE CASCADE,
    PRIMARY KEY(blocker,blocked), CHECK(blocker<>blocked)
);
CREATE INDEX blocked_reverse ON blocked_users(blocked,blocker);
CREATE VIEW hidden_members AS
    SELECT blocker AS viewer, blocked AS member FROM blocked_users
    UNION ALL SELECT blocked, blocker FROM blocked_users;
CREATE TABLE post_likes (
    post_id bigint REFERENCES posts ON DELETE CASCADE,
    member_id bigint REFERENCES users ON DELETE CASCADE,
    PRIMARY KEY(post_id,member_id)
);
CREATE TABLE post_comments (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE,
    author_id bigint NOT NULL REFERENCES users,
    body varchar(1000) NOT NULL CHECK(btrim(body)<>''),
    created_at timestamptz DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE INDEX comment_thread ON post_comments(post_id,id DESC);
CREATE TABLE post_reports (
    post_id bigint REFERENCES posts ON DELETE CASCADE,
    reporter bigint REFERENCES users,
    reason varchar(300) NOT NULL,
    created_at timestamptz DEFAULT CURRENT_TIMESTAMP NOT NULL,
    PRIMARY KEY(post_id,reporter)
);
ALTER TABLE notifications DROP CONSTRAINT notifications_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_type_check CHECK
 (type IN ('REQUESTED','ACCEPTED','REJECTED','CANCELLED','STARTED','COMPLETED','REVIEWED','POST_LIKED','POST_COMMENTED'));
CREATE INDEX social_notice ON notifications(request_id,actor_id,type) WHERE type IN ('POST_LIKED','POST_COMMENTED');
