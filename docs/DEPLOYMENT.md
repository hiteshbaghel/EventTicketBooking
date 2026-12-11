# Deployment (AWS, region ap-south-1)
```
events.hiteshbaghel.in     -> CloudFront -> private S3 (React build)
api.events.hiteshbaghel.in -> EC2 micro: Caddy (HTTPS) -> FastAPI container
                                             -> RDS PostgreSQL (private)
```
## Cost check first
Accounts created from 15 July 2025 get credits (up to $200), not 12 free months.
The Free plan ends after 6 months or when credits run out. EC2, RDS and public IPv4
use those credits. Set a budget alert before creating anything.
No load balancer or NAT gateway.

## Steps
1. Budget alert; IAM user with MFA (do not work as root).
2. RDS PostgreSQL db.t4g.micro, single-AZ, no public access; allow 5432 only from the EC2 security group.
3. EC2 with Docker, ports 80 and 443 only, Elastic IP, SSM role (no SSH).
4. DNS: A record `api.events` to the Elastic IP.
5. S3 bucket (private) + CloudFront; ACM certificate in us-east-1; CNAME `events`.
   Send 403/404 to /index.html so React routes work.
6. On EC2: `/opt/app/.env` with DATABASE_URL, JWT_SECRET, CORS_ORIGINS.
   Caddyfile: `api.events.hiteshbaghel.in { reverse_proxy api:8000 }`
7. GitHub OIDC role for Actions; add repository variables used in deploy.yml.
8. Run migrations, seed the admin, test the full flow.

## CI/CD
- ci.yml: backend tests with PostgreSQL, frontend tests and build, on push and PR.
- deploy.yml: manual until infrastructure exists. It does not run tests itself,
  so run it only on a commit with green CI.
- The GHCR image must be public, or log in to GHCR on EC2.
