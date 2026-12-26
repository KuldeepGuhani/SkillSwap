CREATE TABLE profile_photos (
    user_id bigint PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    image bytea NOT NULL
);
CREATE INDEX skills_direction_members ON user_skills(skill_id,direction,user_id);
CREATE INDEX members_by_name ON users(lower(display_name),id);
