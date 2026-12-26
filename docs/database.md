# SkillSwap database design

## Implemented tables

Hibernate creates the `users` table when Spring Boot starts with the current
development setting `spring.jpa.hibernate.ddl-auto=update`.

| Column | PostgreSQL type | Purpose |
| --- | --- | --- |
| id | bigint | Database-generated primary key |
| display_name | varchar(100) | Name shown to other members |
| email | varchar(254) | Unique email address |
| password_hash | varchar(255) | Encoded password supplied by the registration service |

Those four columns are required. The User constructor trims the name and email
and lowercases the email before saving. PostgreSQL enforces uniqueness on the
stored value. Direct SQL writes must follow the same lowercase convention.

The users table also stores optional profile fields `bio` (500 characters),
`location` (100) and `profile_image_url` (2048). Hibernate sets `created_at`
and `updated_at` on new accounts and updates `updated_at` when the record
changes. For existing accounts, historical timestamps are unknown and can
be null. See [Testing profiles](profiles.md).

Registration hashes passwords using BCrypt before constructing a User.
The profile response contains only the ID, display name and email.

The `refresh_tokens` table stores a generated ID, a unique SHA-256 digest,
a user_id referencing users, and an expires_at timestamp. Each login creates
a row. Refresh replaces that row within a transaction and logout removes it.

The `skills` table holds the shared catalog (id and unique name).
The `user_skills` table links users to skills. Each row has its own ID,
two foreign keys (user_id and skill_id), and a direction (TEACH or LEARN).
PostgreSQL enforces uniqueness across those three fields. See [Testing skills](skills.md).

## Planned relationships

| Table | Proposed columns | Rules |
| --- | --- | --- |
| swap_requests | id, sender_id, recipient_id, offered_skill_id, requested_skill_id, status | Both participants reference users and must differ. Both skills reference skills. |
| reviews | id, swap_request_id, author_id, rating, comment | Each participant can review the other once per completed swap. Ratings range from 1 to 5. |

For example, Kuldeep teaches Java and wants to learn React. Rahul teaches
React and wants to learn Java. Those preferences create four user_skills rows.
If Kuldeep sends Rahul a request, Java is the offered skill and React is the
requested skill. A request starts as PENDING and can be ACCEPTED or REJECTED.
An accepted swap can later be marked COMPLETED.
