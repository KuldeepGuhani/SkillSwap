# Run SkillSwap locally

Start Docker Desktop. In the project directory run `docker compose up -d --wait`,
then run the current SkillSwapApplication in IntelliJ. Restart it if it was
already running before notifications were added.

In a second PowerShell terminal run

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open http://localhost:5173. Vite forwards /api to http://127.0.0.1:8080.
For an alternate backend set `$env:SKILLSWAP_API='http://127.0.0.1:8081'`
before starting Vite. Run `npm.cmd run build` for a production build.
Deployment needs a same-origin /api proxy and an index.html fallback for client routes.

## Try a swap

Use two separate browser windows (regular and private) to sign in as different members.
In My skills choose Java to teach and React to learn for one account. Reverse
the choices for the other. Refresh the dashboard to see new matches.
Send a request, check Notifications on the other account and accept under Requests.
Under Sessions, start the exchange, complete it and leave a review in History.
Reviews shows feedback received. Only completed sessions allow reviews.

The browser uses an HttpOnly session cookie for refresh and holds each
access token in memory. Use localhost or HTTPS for Web Locks, which
coordinate refresh across windows. Use the same frontend origin in each
window. Sign-out applies across the profile. Private windows stay separate.
The app polls
the notification inbox every 15 seconds while visible and checks on focus.
Refresh manually to see changes sooner. Notifications start with new actions.
Older swaps are still visible under Requests and Sessions.

## Notification endpoints

All require a bearer token.

- GET /api/notifications returns the current member's inbox, newest first.
- GET /api/notifications/unread-count returns a number.
- PUT /api/notifications/{id}/read marks an item as read. It returns 204
  for the owner or 404 for an unknown or unrelated notification.
- GET /api/users/me/reviewed-sessions lists request IDs rated by this member.

## Chat with an accepted swap partner

Open Messages in the sidebar or choose Message on a session or accepted
request. Each pair has one conversation across all their accepted swaps.
History remains available after completion. Messages are plain text up to
2,000 characters. A visible conversation marks received messages as read
through the last loaded message. The sidebar shows the total unread count.

The Vite proxy forwards WebSocket upgrades for /api/chat-socket. Production
proxies must forward these upgrades and preserve the original host. STOMP
uses the signed-in user's bearer token on CONNECT. Clients can subscribe
only to /user/queue/chat. After a message commits, the server signals both
inboxes. The browser fetches authorized history over HTTP and also checks
for changes every 30 seconds while visible. The broker runs in one server
process. History currently loads the entire conversation.

## Browser smoke test

Run a separate instance of Spring Boot on 8082 pointing to an empty
disposable PostgreSQL database. From frontend, start a separate Vite instance
with PowerShell using `$env:SKILLSWAP_API='http://127.0.0.1:8082'` followed by
`npm.cmd run dev -- --port 5174 --strictPort`. With Chrome installed, run
`node smoke.mjs` inside frontend. The script routes its API calls to 8082
and creates two accounts and a complete swap there. Use a fresh test
database for each run so older matching users do not affect the test.

