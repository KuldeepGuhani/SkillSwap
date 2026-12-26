# Test the SkillSwap feed

1. From the project root run `docker compose up -d --build app`. Watch
   `docker compose logs -f app` until Spring finishes starting. Ctrl+C stops
   following logs. Flyway adds the posts table to the configured database.
2. Register a local test account at http://localhost:8090/login if needed.
3. Import [the collection](SkillSwap-Posts.postman_collection.json) into Postman.
   Use a private local environment with variables `email` and `password`
   for that test account. Keep credentials and tokens out of exports and Git.
4. Run requests 1 through 5 in order. Sign-in captures the access token and
   publishing captures the new post ID. Look for the post in the feed.
5. Optionally try a second account. Change the environment credentials and run
   only request 1 again, then 4, 5 and 6. Reading should work. Editing and
   deleting should return 403. The collection's normal success assertions
   for 5 and 6 will intentionally fail in this negative test.
6. Sign back in as the author with request 1. Run 6 then 7 to remove the test
   post and verify it returns 404. Clear local variables when finished.

## Request reference

Use Bearer authentication for every posts request. For POST and PUT, send
JSON with a type and 1 to 2000 characters of nonblank text.

```json
{
  "type": "QUESTION",
  "content": "What should I build after learning Java?"
}
```

Types are TIP, QUESTION, ACHIEVEMENT, LEARNING_REQUEST and TEACHING_OFFER.
Optionally add a numeric `skillId` from GET /api/skills. PUT replaces the
whole editable post, so omitting the tag on PUT clears it.

| Method | Path | Success |
| --- | --- | --- |
| POST | /api/posts | 201 with post |
| GET | /api/posts/feed?page=0&size=10 | 200 with newest posts first |
| GET | /api/users/{authorId}/posts | 200 with that member's posts |
| GET | /api/posts/{id} | 200 with post |
| PUT | /api/posts/{id} | 200 with updated post |
| DELETE | /api/posts/{id} | 204 with empty body |

Both lists return `posts`, `page` and `hasNext`. Increment page when hasNext
is true. Page numbering starts at zero and size must be between 1 and 50.
A missing login returns 401. Unknown skills and invalid input return 400.
