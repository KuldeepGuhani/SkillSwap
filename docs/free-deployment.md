# Put the SkillSwap demo online for ₹0

This setup uses one Render Free Docker service and Neon Free PostgreSQL.
Google Apps Script is optional for email. React, REST and WebSocket use
the same HTTPS origin. No custom domain or separate frontend service is needed.
This is a portfolio demo with service quotas and cold starts.

## 1. Test locally

Email verification and password recovery are currently disabled. The email
testing steps below apply only after enabling `skillswap.account-links=true`
in application.properties and rebuilding. For hosted deployments, configure
the mail sender before enabling the feature.

For the Docker quick start, follow the [README](../README.md) and use
http://localhost:8090/login. The instructions below use the separate Vite
and Spring Boot development servers.

Open http://localhost:5173/login. Register with an address you control.
The default development mailer writes text previews to the project folder
`.local-mail`. Open the newest VERIFY file, copy the complete link including
the # portion into your browser and press Verify email. Existing members can
request a link from the profile card. Verification is optional for sign-in.
To test recovery, sign out, select Forgot password, submit your email, and
open the link in the newest RESET file. Choose a new password and sign in.

The files contain private, usable links. Do not share them or publish the folder.
Delete previews when done. No external email is sent in this mode. Each address
can request one link of each kind per minute. A new link replaces the prior
link. Verification links last 24 hours and reset links last 30 minutes. Resetting
invalidates existing access and refresh tokens. Open a fresh link if you reload
the form after the browser has removed the token from its address bar.

## 2. Prepare the repository

Create an empty private repository on GitHub. From the project root in PowerShell
run the following, replacing the URL with your repository address.

```powershell
git init -b main
git add .gitignore .dockerignore Dockerfile render.yaml pom.xml src frontend deploy docs compose.yaml .mvn mvnw mvnw.cmd
git status --short
git diff --cached --stat
```

Review the staged contents. Exclude local passwords, personal files, keys, mail
previews, database backups, node_modules, target, and .env. When ready, publish:

```powershell
git commit -m "Prepare SkillSwap demo"
git remote add origin https://github.com/YOUR-USERNAME/YOUR-REPO.git
git push -u origin main
```

A fresh local clone needs an ignored .env file with POSTGRES_PASSWORD set
before running docker compose up. Keep the original password for existing volumes.

## 3. Set up the online database

1. On [Neon](https://neon.com/pricing) choose Free and create a PostgreSQL
   project. Choose a region near your Render service.
2. Open Connect, turn pooling off and use the direct connection for Flyway.
3. Copy the hostname, database name, role and password separately. The JDBC URL
   looks like `jdbc:postgresql://YOUR-HOST.neon.tech:5432/neondb?sslmode=require`.
   Use your exact database name. Do not include credentials in the URL.

Flyway creates the tables and the catalog initializes on first start. This is
a new database. Local test accounts, chats and photos remain on your computer.

## 4. Optional email sender

Skip this section while account links are disabled. To enable them later,
add MAIL_SCRIPT_URL and MAIL_SECRET to the Render environment manually
using the deployed script URL and matching secret below.

1. Use a dedicated Google account if possible. Go to [Apps Script](https://script.google.com/),
   create a project, and paste the contents of [SkillSwapMail.gs](../deploy/SkillSwapMail.gs).
2. In Project Settings → Script properties add MAIL_SECRET. Use a password manager
   to generate a unique random string of 40 or more characters. Keep it private.
   You will add APP_URL once you have the Render URL.
3. Save, select authorizeMail and run it once to approve the send-mail permission.
4. Choose Deploy → New deployment → Web app. Execute as yourself and allow
   Anyone so the backend can POST to the app. This requires a Google account
   that allows public web apps. The script checks the shared secret and sends
   only the two fixed templates to one address per request.
5. Copy the deployed URL ending with /exec. Never put the secret in the URL,
   frontend, source code or a chat. If editing the script, deploy a new version.

## 5. Launch with Render

On [Render](https://dashboard.render.com/) select New → Blueprint and connect
the private repository. The included [render.yaml](../render.yaml) requests one
Free web service. Check that the cost shows zero before confirming. Do not add
paid storage, a second server, or a Render database.

| Render environment variable | Value |
| --- | --- |
| DATABASE_URL | Neon JDBC URL from step 3 |
| DATABASE_USER | Neon role |
| DATABASE_PASSWORD | Neon password |

Render supplies PORT and RENDER_EXTERNAL_URL. The Dockerfile selects the render
profile. HTTPS terminates at Render. The render profile uses temporary signing
keys, so after a restart clients renew access via their refresh cookie. It is
separate from the self-hosted prod profile. Swagger is disabled online.

Only if enabling email, copy the exact public address after deployment, for example
`https://skillswap-example.onrender.com`, without a trailing slash. Set APP_URL
in **Apps Script's Script properties** to that value. Only then test registration.
Never use localhost as the online APP_URL.

## 6. Check the demo

- Register and sign in. Only if email is enabled, confirm the email, check the profile
  badge, sign out, and test Forgot password. Check spam if needed.
- Refresh /sessions directly, then use two browser profiles to test a swap and chat.
- If email fails, check script authorization, deployment access, APP_URL, matching
  MAIL_SECRET values and available quota. A failed send does not automatically retry.
- Keep the services on their free plans. Set usage alerts where available.
  If a provider requires payment or a paid upgrade, stop before accepting.
  Do not configure an uptime pinger. Disable or remove unused services.

## Limits and references

- [Render Free](https://render.com/docs/free) sleeps after 15 idle minutes
  and shares 750 free instance hours per workspace per calendar month.
  Free bandwidth and build usage are also limited. The filesystem is temporary.
- [Neon pricing](https://neon.com/pricing) lists free storage and compute limits.
  Uploaded profile pictures consume database space.
- [Apps Script quotas](https://developers.google.com/apps-script/guides/services/quotas)
  list 100 email recipients per day for consumer accounts. Quotas can change.
- [Web app deployment](https://developers.google.com/apps-script/guides/web)
  and [Render Blueprints](https://render.com/docs/blueprint-spec) describe the
  deployment settings. No guaranteed availability or permanent free tier is implied.

