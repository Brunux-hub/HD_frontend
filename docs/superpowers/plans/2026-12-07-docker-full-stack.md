# Full-Stack Docker Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Un solo comando `docker compose up --build` levanta PostgreSQL + backend NestJS + frontend Next.js, sin pasos en el host.

**Architecture:** Compose existente (solo `postgres`) se extiende con servicios `backend` y `frontend`. El Dockerfile del frontend pasa a multi-stage (build de Next dentro de Docker → imagen runtime solo con `standalone`). El entrypoint ya existente del backend aplica `prisma db push` + seed al arrancar; el frontend habla con el backend vía el proxy `/api/*` usando `BACKEND_URL=http://backend:8080`.

**Tech Stack:** Docker Compose, Docker multi-stage, node:20-alpine, Next.js 16 (`output: "standalone"`), NestJS + Prisma, PostgreSQL 16.

**Spec:** `docs/superpowers/specs/2026-12-07-docker-full-stack-design.md`

## Global Constraints

- No tocar código de la app (ni `app/`, `lib/`, `features/`, ni `backend/src/`).
- No incluir `backend/.env` (existe y apunta a `localhost`) en ningún build context.
- Puertos del host: `3000` (frontend), `8080` (backend), `5432` (postgres) — deben estar libres.
- Credenciales por defecto del compose: usuario `postgres`, password `postgres`, BD `healthy_pets_db` (ya usadas por el healthcheck existente).
- `npm ci` en el build del frontend requiere `--force`: `package.json` declara `@rolldown/binding-win32-x64-msvc` como devDependency con `os: [win32]`, lo que provoca `EBADPLATFORM` en Linux.
- No hacer commits (no se solicitó).

## Review Focus

- **Cadena proxy completa:** el frontend debe resolver `/api/*` hacia `http://backend:8080` dentro de la red de compose — verificar con `curl http://localhost:3000/api/docs` (debe devolver el HTML de Swagger del backend).
- **Seed automático:** el entrypoint corre `prisma db push` + `npm run prisma:seed || true` — verificar con `psql` dentro del contenedor que `users` tenga filas.
- **Orden de arranque:** backend no debe arrancar antes de que `postgres` esté `service_healthy` (el healthcheck `pg_isready` ya existe); el frontend debe esperar a que el backend esté `service_healthy` (nuevo healthcheck contra `/api/docs`).
- **`.env` local fuera de la imagen:** verificar que `backend/.dockerignore` excluye `.env` (ya existe el archivo local) — si no, el build copiaría un `DATABASE_URL` de `localhost` (aunque lo de compose tendría precedimiento, no debe viajar a la imagen).
- **Imagen frontend standalone:** Next copia `.next/standalone` + `.next/static` + `public`; si falta `server.js` en la imagen, el contenedor muere al iniciar — verificar con `docker compose ps` en estado `running`/`healthy`.

---

### Task 1: Frontend Dockerfile multi-stage + .dockerignore

**Files:**
- Modify: `Dockerfile` (raíz, reemplazo completo)
- Modify: `.dockerignore` (raíz)

**Interfaces:**
- Produces: imagen `frontend` construible con `docker build .` en la raíz; sirve `node server.js` en `:3000` con `BACKEND_URL` leída en runtime.

- [ ] **Step 1: Reemplazar `Dockerfile` (raíz) por versión multi-stage**

```dockerfile
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci --force
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
ENV NODE_ENV=production
ENV PORT=3000
ENV HOSTNAME="0.0.0.0"
COPY --from=build /app/public ./public
COPY --from=build /app/.next/standalone ./
COPY --from=build /app/.next/static ./.next/static
EXPOSE 3000
CMD ["node", "server.js"]
```

- [ ] **Step 2: Actualizar `.dockerignore` (raíz)**

Reemplazar las líneas `.next/cache` y `.next/dev` por `.next` completo (el build ocurre dentro de Docker; el `.next` del host no debe entrar al contexto). Debe quedar:

```
node_modules
.next
.git
backend
dist
*.log
.env*
```

- [ ] **Step 3: Verificar que la imagen construye**

Run: `docker build -t healthy-pets-frontend-test .`
Expected: BUILD SUCCESSFUL (sin errores `EBADPLATFORM` ni de `next build`)

- [ ] **Step 4: Verificar que el contenedor arranca y sirve**

Run: `docker run -d --rm -p 3100:3000 --name fp-test healthy-pets-frontend-test; sleep 3; curl -s -o /dev/null -w "%{http_code}" http://localhost:3100/; docker stop fp-test`
Expected: `200` (o `307`/`308` de redirect de Next — cualquier 2xx/3xx, no `502` ni exit del contenedor)

### Task 2: Servicios `backend` y `frontend` en docker-compose.yml

**Files:**
- Modify: `docker-compose.yml`
- Modify: `backend/.dockerignore`

**Interfaces:**
- Consumes: imagen frontend del Task 1 (build desde raíz) y servicio `postgres` existente.
- Produces: servicios `backend` (`:8080`) y `frontend` (`:3000`) con healthchecks; variables `DATABASE_URL`, `BACKEND_URL` resueltas por compose.

- [ ] **Step 1: Agregar `.env` a `backend/.dockerignore`**

Agregar la línea `.env` al archivo (evita copiar el `backend/.env` local que apunta a `localhost`).

- [ ] **Step 2: Agregar servicios `backend` y `frontend` a `docker-compose.yml`**

Mantener el servicio `postgres` y el `volumes` existentes tal cual. Agregar:

```yaml
  backend:
    build: ./backend
    container_name: healthy-pets-backend
    restart: unless-stopped
    environment:
      DATABASE_URL: postgresql://postgres:${DB_PASSWORD:-postgres}@postgres:5432/${DB_NAME:-healthy_pets_db}?schema=public
      JWT_SECRET: ${JWT_SECRET:-local-dev-jwt-secret}
      JWT_EXPIRATION: ${JWT_EXPIRATION:-24h}
      FRONTEND_URL: ${FRONTEND_URL:-http://localhost:3000}
      PORT: "8080"
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/api/docs"]
      interval: 5s
      timeout: 5s
      retries: 30
      start_period: 90s

  frontend:
    build: .
    container_name: healthy-pets-frontend
    restart: unless-stopped
    environment:
      BACKEND_URL: http://backend:8080
    ports:
      - "3000:3000"
    depends_on:
      backend:
        condition: service_healthy
```

Notas para el implementador:
- `wget` existe en `node:20-alpine` (busybox); el backend solo escucha cuando `dist/main` está corriendo, es decir, después de `db push` + seed.
- `start_period: 90s` cubre la primera ejecución de `prisma db push` + seed.

- [ ] **Step 3: Validar la sintaxis del compose**

Run: `docker compose config`
Expected: YAML válido, servicios `postgres`, `backend`, `frontend` presentes, sin errores de interpolación

### Task 3: Verificación end-to-end

**Files:** ninguno (verificación)

**Interfaces:**
- Consumes: Tasks 1 y 2.

- [ ] **Step 1: Levantar todo**

Run: `docker compose up --build -d`
Expected: los 3 servicios en estado `running`/`healthy` — verificar con `docker compose ps` (que `backend` aparezca `healthy`, no `starting` indefinidamente)

- [ ] **Step 2: Verificar frontend en el host**

Run: `curl -s -o /dev/null -w "%{http_code}" http://localhost:3000/`
Expected: `200` (o redirect 3xx)

- [ ] **Step 3: Verificar backend directo**

Run: `curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/docs`
Expected: `200`

- [ ] **Step 4: Verificar la cadena proxy frontend → backend (Review Focus)**

Run: `curl -s http://localhost:3000/api/docs | Select-String -Pattern "Swagger" -Quiet`
Expected: `True` (el proxy devolvió el HTML de Swagger del backend)

- [ ] **Step 5: Verificar seed (Review Focus)**

Run: `docker compose exec backend npx prisma db execute --stdin` con `SELECT count(*) FROM users;` — o más simple:
`docker compose exec postgres psql -U postgres -d healthy_pets_db -t -c "SELECT count(*) FROM users;"`
Expected: número `> 0` (el seed pobló usuarios)

- [ ] **Step 6: Reporte final**

Resumen: `docker compose ps` + las 4 salidas anteriores. Dejar el stack corriendo (no hacer `down`) salvo que el usuario pida pararlo.
