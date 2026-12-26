# Community features and manual checks

Run Docker Desktop, open PowerShell at the project root and use
`docker compose up -d --build`. Watch `docker compose logs -f app` until
Spring starts. Ctrl+C exits the log viewer. Visit http://localhost:8090/feed.
V4 and V5 create the new tables. Keep your existing .env and volume.
For valuable data, follow the backup steps in [operations](operations.md)
before upgrading.

Use two different browser profiles, such as a regular and an incognito
window. Two regular tabs share the same sign-in.

1. Register or sign in as A. In the profile card choose Hindi and English
   and press **Save languages**. Reopen the card to confirm the selection.
2. Choose **Learning feed**, **New post**. Publish a Hindi question tagged
   Java. Use **My posts** to edit it. Refresh the page to check persistence.
3. Sign in as B. In Discover, choose Hindi and search for A. In Learning
   feed choose Hindi. Check that you can read A's question but cannot edit it.
4. Like it, undo the like, then like it again. Add a comment and remove it.
   Add another comment. Refresh A's page, open Notifications and follow
   the link to that post. Check that the like count is one.
5. From B's feed block A. Their posts should disappear. Check Discover and
   Matches too. Existing sessions and message history are retained. New chat
   sends and new swap requests between these members are denied.
6. Unblock A in B's profile card. Refresh the feed. Report A's post using
   a test reason. It disappears for B while A can still see it.
7. As A, delete the test post. This also removes its comments, likes,
   reports and post notifications. Check on desktop and a narrow phone screen.
8. Repeat the existing login, logout, skill matching, swap, chat and review
   checks. Try refreshing during sign-in and after opening a second tab.

## Scope and review

The language picker labels content and filters members. It does not translate
text. Reports are private records for manual review. There is no automated
ban or moderator UI. An authorized local operator can inspect pending records
before deleting the test post with this read-only command.

```powershell
docker compose exec postgres psql -U kuldeep -d skillswap -c "SELECT post_id, reason, created_at FROM post_reports ORDER BY created_at DESC LIMIT 20"
```

For API testing see [the post collection](posts.md). The browser script
`frontend/community.test.mjs` creates test users and expects a disposable
local app on port 15173 with Chrome installed. Use only on test data.
