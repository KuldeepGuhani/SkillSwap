# Try SkillSwap authentication locally

Run `docker compose up -d --wait` from the project directory, then start
`SkillSwapApplication` in IntelliJ. In Postman, use the base URL
`http://localhost:8080/api/auth`. For POST requests choose **Body → raw → JSON**.

1. Send **POST /register** with the example below. Use a unique email. A 201
   response contains the new account ID, display name and normalized email.
   A duplicate email returns 409. Invalid fields return 400. Passwords must
   have at least 12 characters and fit within 72 UTF-8 bytes.

   ```json
   {
     "displayName": "Sam",
     "email": "sam@example.com",
     "password": "Local example only 42"
   }
   ```

2. Send **POST /login** with the same email and password.

   ```json
   {"email":"sam@example.com","password":"Local example only 42"}
   ```

   Save the returned `accessToken` and `refreshToken` privately. The
   `expiresIn` field is the access token lifetime in seconds (900).

3. Send **GET /me**. Under **Authorization → Bearer Token**, paste the access
   token. You should see your profile. Without the token the response is 401.

4. Send **POST /refresh** with **No Auth** and this body, replacing the sample
   value with the latest refresh token.

   ```json
   {"refreshToken":"paste-current-refresh-token-here"}
   ```

   Replace both tokens with the new pair. Each refresh token works once.
   The refresh window ends seven days after login, even after rotation.

5. Send **POST /logout** with the same body format and the newest refresh
   token. A 204 response has no body. Discard both tokens on the client.
   Logout revokes that login's refresh token. An issued access token can
   still be used until it expires or the local app restarts.

## Development settings

The application generates an RSA key pair at startup. Refresh tokens survive
restarts because PostgreSQL stores their SHA-256 digests. Each login creates
a separate session. Expired sessions are rejected but have no cleanup job yet.
All accounts currently receive the USER role. No administrator role is defined.

Use HTTPS and persistent, securely managed signing keys before deployment.
The API accepts credentials through JSON and bearer headers. Revisit CSRF
protection if a browser client later uses cookies for authentication.
