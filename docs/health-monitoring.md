# ShopSphere health monitoring

- Public backend GET/HEAD `/actuator/health`: aggregate status only. UP returns HTTP 200; DOWN or OUT_OF_SERVICE returns 503 by default. No credentials or component details are public. SMTP is excluded from readiness.
- Admin dashboard > System health: polls `GET /api/admin/system-health` every 30 seconds while open. Existing server-side admin authorization protects this route. It reports application/database status, JVM heap, process CPU, uptime, live threads and Micrometer HTTP timing and error totals. No request payloads, identities or secrets are returned. Counters reset on restart and are per instance.
- Database-based admin authorization means an outage can prevent dashboard access; use Render and external monitoring to detect that condition.

## Validate before deployment
From App, run `mvn test` with Java 25 and `docker build -t shopsphere-backend .`. From App/frontend run `npm ci`, `npm test` and `npm run build`. Test the public endpoint, verify anonymous and customer access to the admin endpoint fails, and verify a signed-in administrator can open System health. Confirm non-health Actuator endpoints are not publicly exposed.

## Render
Use the existing backend web service connected to the repository. Confirm the build context/Dockerfile point to App and the database profile and existing secret environment variables remain configured. The backend listens on Render's PORT. Set Settings > Health Check Path to `/actuator/health`. Deploy the tested commit and confirm Render shows a healthy deploy and the public backend endpoint returns UP. Deploy the existing frontend from the same commit; verify its /api proxy routes requests to the actual backend and preserves the existing authentication setup (the repository's Docker nginx config uses the local Compose hostname backend). Do not create a replacement service or publish secrets.

For independent alerting, configure an HTTP monitor to check the actual public backend URL plus /actuator/health, and a separate check for the storefront URL. Alerting accounts, historical retention and external checks must be configured separately. No paid monitoring service is required by this change.
