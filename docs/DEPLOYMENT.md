# Release and deployment guide

This guide is for the existing Render backend, PostgreSQL and Vercel frontend. Do not enable public demo admin accounts or the CPU-intensive Ollama model on the hosted backend.

## 1. Release gate

- Merge the upgrade into main only after the latest GitHub Actions backend and frontend jobs pass, and hosted database and credentials have been reviewed.
- Verify the new deployment explicitly. A successful push does not mean a live service was updated.
- Back up your current hosted database and any important uploads before changing its schema or redeploying. If it contains real data, verify restoration in an isolated database first.
- Confirm the Render and PostgreSQL plans and expiry. Do not buy paid resources unless intended.
- Check Render's branch and auto-deploy settings and Vercel's production branch before merging. Pause auto-deploy if you need to coordinate the database and backend.

## 2. Security before publishing

The earlier revision publicly documented privileged demo credentials. Removing those credentials from the README does not revoke them, or remove them from Git history. Treat any previously published credentials as compromised.

- Do not reuse historical passwords, database credentials or JWT signing secrets. Generate a fresh unpredictable JWT secret (at least 32 random bytes), and rotate any previously exposed database or other service credentials at their providers. Do not paste those values in chat, documentation or GitHub.
- Set APP_DEMO_ENABLED=false and APP_AI_ENABLED=false. Remove APP_DEMO_PASSWORD from hosted configuration if present. The demo-disabled setting prevents new seeds but **does not disable existing demo accounts**.
- On an existing database, review all privileged accounts and explicitly rotate or disable public demo accounts before reopening the service. Invalidate old tokens by rotating the JWT signing secret. Do not delete users that are referenced by issues and audit history.
- If the database expired or the existing data is intentionally disposable, a new empty database is simpler. Confirm the decision and keep backups before switching. Do not run reset or drop commands against existing data.
- For a fresh database, once deployed, register separate private accounts through the citizen registration form. For administrative setup, use an authenticated database console or psql connection, not an exposed API, to promote only your personally verified unique usernames. Never expose the admin/official credentials publicly. Example (replace the placeholders only after confirming account ownership):

```sql
BEGIN;
SELECT username, role FROM users
WHERE username IN ('REPLACE_WITH_YOUR_ADMIN_USERNAME', 'REPLACE_WITH_YOUR_OFFICIAL_USERNAME');
UPDATE users SET role = 'ADMIN'
WHERE username = 'REPLACE_WITH_YOUR_ADMIN_USERNAME' AND role = 'CITIZEN';
UPDATE users SET role = 'OFFICIAL'
WHERE username = 'REPLACE_WITH_YOUR_OFFICIAL_USERNAME' AND role = 'CITIZEN';
SELECT username, role FROM users
WHERE username IN ('REPLACE_WITH_YOUR_ADMIN_USERNAME', 'REPLACE_WITH_YOUR_OFFICIAL_USERNAME');
-- Check exactly one row was updated for each intended account.
-- COMMIT only if verified; otherwise ROLLBACK.
```

After checking, run COMMIT or ROLLBACK in that same SQL session. Sign out and sign back in to obtain the updated role in the UI. The safest public demo is citizen registration plus a recorded walkthrough of privileged functionality.

## 3. PostgreSQL migration review

Check whether the hosted database is still active and whether it has an existing Flyway history (run read-only):

```sql
SELECT to_regclass('public.flyway_schema_history');
```

If it exists:

```sql
SELECT installed_rank, version, description, success
FROM public.flyway_schema_history
ORDER BY installed_rank;
```

Verify the history and a backup before deploying. The upgrade adds V11 and V12, and uses Hibernate schema validation. Baseline-on-migrate is disabled by default so an unknown non-empty schema fails closed instead of being silently adopted. Do not modify applied migration files, force a baseline, repair failed history or drop legacy tables to bypass errors. If a previously populated database has no migration history or schema conflicts, stop and plan the migration against a backup first.

## 4. Render backend settings

Use the existing web service only after the release gate and database checks pass.

| Setting | Value |
|---|---|
| Repository | ARAVEEDUTRIVIKRAM/Local_Environmental_Issue_Reporting_System |
| Branch | main (after approved merge) |
| Runtime | Docker |
| Root directory | Repository root |
| Dockerfile path | ./Dockerfile |
| Health check path | /actuator/health |

Set the following environment variables privately in the Render dashboard.

| Variable | Value / purpose |
|---|---|
| SPRING_DATASOURCE_URL | JDBC PostgreSQL connection URL for the chosen database |
| SPRING_DATASOURCE_USERNAME | Database username from the provider |
| SPRING_DATASOURCE_PASSWORD | Database password from the provider |
| APP_JWT_SECRET | Newly generated private secret, at least 32 random bytes (e.g. 64 hex chars) |
| APP_DEMO_ENABLED | false |
| APP_AI_ENABLED | false |
| SPRING_FLYWAY_BASELINE_ON_MIGRATE | false |
| SPRING_AI_MODEL_CHAT | none |
| SPRING_AI_MODEL_EMBEDDING | none |

Use the provider's connection hostname, database and TLS requirements; Spring needs a JDBC URL beginning with jdbc:postgresql://, not the provider's raw postgres:// URL. The app binds to Render's PORT environment variable automatically. Do not change provider passwords without updating the matching app settings.

If image persistence is required, configure durable storage separately; free Render filesystem contents can disappear on restart or redeploy. Use only synthetic/demo images. Local Docker named volumes are not a substitute for hosted durable storage.

## 5. Vercel frontend settings

The frontend is Create React App, not Vite.

| Setting | Value |
|---|---|
| Production branch | main |
| Root directory | frontend |
| Framework preset | Create React App |
| Install command | npm ci |
| Build command | npm run build |
| Output directory | build |
| REACT_APP_API_URL | Your verified HTTPS Render backend origin, without trailing slash |

The supplied frontend/vercel.json supports frontend routes on page reload. React environment variables are resolved at build time, so redeploy after changing REACT_APP_API_URL. It is a public base URL, not a place for secrets.

The backend allows the original frontend origin https://local-environmental-issue-reporting.vercel.app and http://localhost:3000. If your production frontend changed to a different origin, update the exact allowed origin in SecurityConfig.java on the upgrade branch, test it, and redeploy. Do not allow arbitrary origins simply to fix CORS.

## 6. Verify after release

- Confirm the backend deployment reports a healthy instance, Flyway migrations succeeded and logs show no schema errors. Open the backend /actuator/health endpoint; expect UP.
- Open the actual Vercel URL in a private browsing window, including a direct refresh at /login. Register and sign in with a fresh citizen account.
- Create a synthetic test report, search/filter it, open details, and test with an optional image. Sign in using your private official account and progress the report to RESOLVED; verify the history and notification. Check admin analytics with a private admin account.
- Verify a citizen cannot access privileged APIs. Verify AI controls are hidden with the feature disabled; validate the AI-specific functionality separately in the local stack.
- Record a short walkthrough showing AI suggestions and semantic matches locally, state transitions and the admin analytics. Never show login secrets, real personal information, JWTs or sensitive database details.
- Only then label the updated hosted URL as a working demo in your resume or README.

If deployment fails, review logs privately and stop. Redeploying an earlier binary after database migrations is not automatically a safe rollback; restore from the verified backup if a schema rollback is required.

## Hosting references

- https://render.com/docs/deploys
- https://render.com/docs/docker
- https://render.com/docs/free
- https://vercel.com/docs/frameworks/frontend/create-react-app
- https://vercel.com/docs/rewrites

Hosting plans and limits can change. Check the provider dashboard before deploying.
