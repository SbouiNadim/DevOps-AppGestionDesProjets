---
name: docker-specialist
description: Docker and Docker Compose guidance for the AppGestionDesProjets DevOps project (Spring Boot backend, Angular plus Nginx frontend, MySQL), covering Dockerfiles, multi-stage builds, .dockerignore, Compose services, networks, volumes, health checks, image tagging and pushing, and container troubleshooting. Use when writing or reviewing a Dockerfile or docker-compose.yml, building or running containers, or diagnosing a container that fails, restarts, is unhealthy or can't reach another service.
---

# Docker Specialist

## Project facts (confirmed 2026-12-12 in `~/DevOps-AppGestionDesProjets`, WSL Ubuntu)

- `docker-compose.yml` services: `mysql-db` (mysql:8.0, volume `mysql_data`, healthcheck), `backend` (build `./backend`, image `nadimsboui/gestion-backend:1`, `8085:8080`, waits for `mysql-db` healthy), `frontend` (build `./frontend`, image `nadimsboui/gestion-frontend:1`, `4200:80`). All on network `app-net`.
- `backend/Dockerfile` (Maven build, then a Java runtime), `frontend/Dockerfile` (Node build, then Nginx with `frontend/nginx.conf`). Both have a `.dockerignore`.
- Note: `backend/backend/` is a nested copy of the Maven project. Find out which one the Dockerfile builds before changing anything.
- **Secrets:** the compose file currently contains DB credentials in plain text. Never echo them; recommend moving them to an untracked `.env` file referenced as `${MYSQL_ROOT_PASSWORD}` (propose this; don't apply it without approval).
- Jenkins was last reported on host port 8080 and SonarQube on 9000. Check for port conflicts before publishing new ports.

## Key concepts

- **Image** = read-only template built from a Dockerfile (layers). **Container** = a running instance of an image with its own writable layer.
- **Layer caching**: each instruction is a layer, and a changed layer invalidates everything after it. Copy dependency manifests first (`pom.xml`, `package*.json`), install, *then* copy the source, so code edits don't redownload dependencies.
- **Multi-stage build**: a heavy build stage (JDK plus Maven, Node) produces artifacts; a slim runtime stage (JRE, Nginx) copies only those. The result is smaller and safer images.
- **Build time vs runtime**: `ARG` exists only during the build; `ENV` and Compose `environment:` exist at runtime. Spring reads `SPRING_DATASOURCE_URL` at runtime; Angular's `environment.ts` is baked at **build** time.
- **Networking**: on a Compose network, containers reach each other by **service name** (`mysql-db:3306`). Inside a container, `localhost` means *that container*. `ports: "8085:8080"` = host:container.
- **Volumes**: named volumes (`mysql_data`) persist data beyond the container's life. `docker compose down -v` **deletes them** and the database with them.
- **Healthcheck vs depends_on**: `depends_on` alone only orders startup; `condition: service_healthy` waits for the healthcheck to pass.

## Workflow

1. **Inspect (read-only)**
   ```bash
   docker compose config          # validates and renders the final config (redact secrets before sharing)
   docker compose ps              # state and health
   docker ps -a --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
   docker volume ls; docker network ls
   ss -ltnp | grep -E ':(8080|8085|4200|9000|3306)\b'   # who owns the ports
   ```
2. **Plan**: state what changes (Dockerfile line, Compose key) and why; check port and volume impact.
3. **Edit** the Dockerfile or Compose file (with approval for shared or infra files).
4. **Build and run** (ask before restarting running containers the user depends on):
   ```bash
   docker compose build <service>
   docker compose up -d <service>
   docker compose logs -f --tail=100 <service>
   ```
5. **Verify** (below), then report.

## Dockerfile best practices (checklist)

- Pin base image tags (`eclipse-temurin:21-jre`, `nginx:1.27-alpine`), never `latest`.
- Multi-stage: the build stage uses the Maven wrapper or Maven image; the runtime stage uses a JRE only.
- `.dockerignore` excludes `target/`, `node_modules/`, `.git/`, `.env`, IDE folders.
- Run as a non-root user in the runtime stage when feasible.
- One process per container; use the exec-form `ENTRYPOINT ["java","-jar","/app/app.jar"]` so signals reach the JVM.
- Add `HEALTHCHECK` or a Compose `healthcheck` for the backend (e.g. curl on `/actuator/health` if Actuator exists and curl is in the image).
- No secrets in `ARG`/`ENV`/`COPY`, because they stay in the image history.

## Verification

- `docker compose config` exits 0.
- `docker compose build` succeeds; image sizes are reasonable (`docker images`).
- `docker compose ps` shows each service **healthy** (or running, if it has no healthcheck), not restarting.
- Frontend: `curl -I http://localhost:4200` returns 200; the page loads in a browser.
- Backend: `curl http://localhost:8085/<endpoint or actuator/health>` responds; the logs show a successful DB connection.
- Data persists across `docker compose restart mysql-db`.
- No secrets in `docker history <image>` or in the logs you share.

## Troubleshooting

| Symptom | Diagnosis |
|---|---|
| Container exits immediately | `docker compose logs <svc>`; check the entrypoint and jar path; `docker run -it --entrypoint sh <image>` to inspect |
| `Restarting (1)` loop | App crash at startup, often DB unreachable or a bad env var |
| Backend: `Communications link failure` | DB not ready (healthcheck), wrong host (`localhost` instead of `mysql-db`), wrong credentials |
| `port is already allocated` | Another container or process holds the host port (Jenkins on 8080?); change the host side of the mapping |
| Frontend 404 on refresh of a deep link | Nginx needs `try_files $uri $uri/ /index.html;` |
| Frontend can't reach the API (CORS or connection) | The browser calls `localhost:8085` from the **host**, not `backend:8080`; configure the API URL or an Nginx proxy |
| Build slow every time | Layer order defeats caching; `.dockerignore` missing |
| `no space left on device` | Report the usage (`docker system df`). Pruning requires explicit approval |

## Common mistakes

- Using `localhost` in a container to reach another container (use the service name).
- Putting passwords in the Dockerfile, the image or a committed compose file.
- `depends_on` without a healthcheck, so the backend starts before MySQL is ready.
- Rebuilding with `--no-cache` every time instead of fixing layer order.
- "Fixing" disk or state issues with `down -v` or a prune, which destroys the DB data.

## Never without explicit approval

`docker compose down -v`, `docker volume rm`, `docker system prune`, `docker image prune -a`, `docker rm -f` on containers you didn't create, pushing images to Docker Hub, or changing published ports used by Jenkins or SonarQube.

## Example prompts

- "Review backend/Dockerfile for caching, size and security."
- "The backend container keeps restarting. Diagnose it without deleting anything."
- "Move the MySQL credentials out of docker-compose.yml into a .env file. Show the plan first."
- "Explain image vs container vs volume using our compose file."
