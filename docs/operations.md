# SkillSwap operations

## Local database upgrades

Keep the existing Docker volume. Start PostgreSQL with `docker compose up -d --wait`.
Before upgrading a database, save a PostgreSQL custom-format backup outside
the repository. In PowerShell, run these commands from the project root.

```powershell
docker compose exec -T postgres pg_dump -U kuldeep -Fc -f /tmp/skillswap.dump skillswap
docker compose exec -T postgres pg_restore -l /tmp/skillswap.dump
docker compose cp postgres:/tmp/skillswap.dump "$HOME/skillswap-backup.dump"
```

Use a unique output name for each backup and keep it private. Verify by restoring
into a separate empty database before relying on it. For example, inside the
same container, use `createdb -U kuldeep skillswap_restore_check` followed by
`pg_restore --exit-on-error -U kuldeep -d skillswap_restore_check /tmp/skillswap.dump`.
Check record counts and run application tests against the restored database.
For a hosted database configure automated encrypted backups, retention, and
regular restore checks with your provider.

Flyway runs at startup. Empty databases run V1 and V2. Local nonempty databases
without migration history are baselined at V1. This assumes the full nine-table
schema through chat. Confirm the database name and schema before first start.
Production disables automatic baselining. Explicitly baseline an existing production
database only after verifying its schema and backup. Hibernate validates mappings.
Add new numbered SQL files instead of editing applied migrations.

## Configuration

For local development start the updated Spring application, then follow
[the frontend instructions](frontend.md). Swagger UI at /docs and JSON at
/v3/api-docs are enabled locally. Use the backend port. For a bearer token,
POST /api/auth/login with local credentials. Keep credentials private.

For production use the prod Spring profile with:

- DATABASE_URL (PostgreSQL JDBC URL), DATABASE_USER and DATABASE_PASSWORD
- TLS_KEYSTORE (file: URI to PKCS12) and TLS_KEYSTORE_PASSWORD
- SIGNING_KEYSTORE (separate file: URI to PKCS12 containing the RSA signing key
  and certificate), SIGNING_PASSWORD and SIGNING_ALIAS

Supply these through the host's secret manager. The app expects HTTPS on the
Spring connection. Forward /api including WebSocket upgrades from the same origin.
Documentation endpoints are disabled in prod. Keep key material outside source
control and use different keys for TLS and token signing. Test HTTPS, database
restore and startup with actual deployment credentials before deployment.

## Discover and photos

GET /api/users/discover accepts q, location, teach and learn skill IDs, minimum
rating, sort (NAME or RATING), zero-based page and size (1 to 48). Results exclude
the caller and expose only public profile fields. Search works independently of
the two-way matching rule for sending invitations.

PUT /api/users/me/photo accepts a multipart file field named file. JPEG and PNG
must be at most 2 MiB, 16 megapixels, and 8192 pixels per side. The server crops
a square at the center and re-encodes a PNG up to 512 pixels wide. Only the
processed image is saved in PostgreSQL. A signed-in member can retrieve it
through GET /api/users/{id}/photo. DELETE /api/users/me/photo removes it.
External HTTPS photo URLs remain supported.

## Testing

Use a disposable database. Run Maven tests with a separate JDBC URL, e.g.
`./mvnw.cmd -o test "-Dspring.datasource.url=jdbc:postgresql://localhost:5432/skillswap_test"`
after caching dependencies. See [frontend.md](frontend.md) for browser tests.

