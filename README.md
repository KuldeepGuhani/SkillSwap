# SkillSwap

Find someone who teaches a skill you want to learn and offer a skill in return.
Members can discover matches, send swap requests, schedule sessions, chat,
receive notifications and leave reviews.

## Run a local copy

Install Git and Docker Desktop (or Docker Engine with Compose v2). Start Docker
and select Linux containers. Copy the HTTPS address from GitHub's **Code** menu
and replace YOUR-USERNAME below. Private repositories require access.

```sh
git clone https://github.com/YOUR-USERNAME/SkillSwap.git
cd SkillSwap
docker compose up --build
```

Already have the source? Run just the last command from the folder containing
`compose.yaml`. The first build downloads dependencies. When Spring logs
`Started SkillSwapApplication`, open [SkillSwap](http://localhost:8090/login).
Docker builds React and Java. Flyway creates the tables automatically.

The default password is public and intended only for a local demo on a trusted
computer. Both ports bind to loopback. For a custom password, copy
`.env.example` to `.env` and edit it **before** the first database start.
Keep an existing `.env` intact. Changing it won't update an existing database.
An existing Compose project with the same name may reuse its database.

## Check the app

See [community checks](docs/community-checks.md) for the learning feed,
comments, languages, reporting and blocking.

1. Register a test account with a password of at least 12 characters. Sign in.
2. Add a skill, refresh the page and check that the skill is still there.
3. Visit Sessions and refresh. The page should reopen without a server error.
4. In a private browser window, create a second account. Add complementary
   skills, find the other member, send a swap request and accept it there.
5. Stop with Ctrl+C and start again with `docker compose up`. Sign back in
   to confirm your data survived. The database uses a named volume.

Email verification and password recovery are disabled by default. To restore
both, set `skillswap.account-links=true` in `src/main/resources/application.properties`
and rebuild the app. The following mail instructions apply only when enabled.

Local mail stays in the app container. After requesting a verification or
reset link, run this in a second terminal in the project folder.

```sh
docker compose cp app:/tmp/skillswap-mail/. .local-mail
```

Open the newest matching file privately and use the entire URL including
the fragment. Repeat the copy after new requests. Container recreation
removes uncopied previews. Never publish previews, passwords or tokens.

## Screenshots

![SkillSwap sign in](docs/login.png)

![Sessions after signing in](docs/sessions.png)

## Architecture

```mermaid
flowchart LR
    A[Browser with React] <-->|HTTP and WebSocket on 8090| B[Spring Boot and Spring Security]
    B -->|JPA and Flyway| C[(PostgreSQL 17)]
    B --> D[Local mail previews]
```

Vite builds the React frontend. Maven packages it inside the Java 21
application. Spring Boot serves the UI, REST API and chat on one origin.
Explore the [interactive API docs](http://localhost:8090/docs) locally.

## Troubleshooting

- Run `docker compose ps` and `docker compose logs --tail 80 app` to check startup.
- If another database uses port 5432, change the host side of the mapping
  in compose.yaml to `127.0.0.1:15432:5432`. Keep the internal port at 5432.
- For IntelliJ and Vite development, set POSTGRES_PASSWORD in .env,
  start only the database with `docker compose up -d postgres` and use
  the original port 5432. Start Spring Boot on 8080 and Vite on 5173.
- `docker compose down` removes containers and keeps database data.
  Adding `-v` deletes the database volume.

## Sharing and hosting

Push the source repository including the Dockerfile, compose.yaml, frontend,
Java sources and .env.example. Exclude .env, .local-mail, target and node_modules.
The hosting ZIP is a smaller bundle and omits local setup files.
See the [online deployment guide](docs/free-deployment.md) for hosted settings.

Future improvements could include automated browser tests for a two-member
swap and a continuous integration check for the Docker build.

