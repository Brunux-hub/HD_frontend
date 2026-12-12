# Diseño: Correr frontend, backend y BD solo con Docker

Fecha: 2026-12-07
Estado: aprobado (Opción A)

## Intención

Un solo comando — `docker compose up --build` — levanta PostgreSQL, el backend NestJS y el frontend Next.js, sin instalar nada en el host.

## Enfoques considerados

- **A (elegido):** compose completo + Dockerfile de frontend multi-stage. Cero pasos en el host.
- **B:** conservar el Dockerfile actual del frontend (exige `npm run build` previo en el host). Descartado: rompe "cero instalación en el host".
- **C:** eliminar el servicio `postgres` y usar el Postgres embebido del backend. Descartado: BD escondida en un contenedor, contradice el compose existente con healthcheck.

## Decisiones

1. **Frontend (`Dockerfile` raíz) → multi-stage:**
   - Etapa 1 (`build`): `node:20-alpine`, copia `package*.json`, `npm ci`, copia el código, `npm run build` (Next ya tiene `output: "standalone"` en `next.config.ts`).
   - Etapa 2 (runtime): copia `.next/standalone`, `.next/static` y `public`, corre `node server.js` en el puerto 3000.
   - El Dockerfile actual (que copia `.next/standalone` pre-generado) se reemplaza.
2. **`docker-compose.yml` — servicios nuevos:**
   - `postgres`: se mantiene igual (imagen, healthcheck, volumen).
   - `backend`: build desde `./backend`, `depends_on: postgres` (condición `service_healthy`), expone `8080:8080`. Variables: `DATABASE_URL` apuntando al servicio `postgres` (credenciales por defecto del compose), `JWT_SECRET`/`JWT_EXPIRATION` con defaults locales, `FRONTEND_URL=http://localhost:3000`. El entrypoint ya existente hace `prisma db push` + seed al arrancar.
   - `frontend`: build desde la raíz, expone `3000:3000`, `depends_on: backend`, variable `BACKEND_URL=http://backend:8080` (la lee el proxy en `app/api/[...path]/route.ts:11`).
3. **`.dockerignore` (raíz):** excluir `.next` completo (el build ocurre dentro de Docker) además de lo actual (`node_modules`, `backend`, etc.).
4. **`.dockerignore` de `backend`:** se mantiene el actual.

## No objetivos

- No se toca el código de la app (frontend/backend).
- No se configura despliegue en producción (Vercel sigue igual).

## Verificación

- `docker compose up --build` arranca los 3 servicios.
- `http://localhost:3000` responde y el login/consultas pasan por el proxy al backend (`/api/*` → backend).
- Swagger en `http://localhost:8080/api/docs`.
- Datos de prueba visibles tras el seed automático.
