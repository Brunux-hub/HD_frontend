# Seed Credentials Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que `docker compose up --build` siembre exactamente la tabla de credenciales acordada (4 usuarios staff con email como username), sin tocar código de backend/frontend.

**Architecture:** El entrypoint del contenedor backend ya corre `prisma db push` + `npm run prisma:seed` en cada arranque. Se modifica únicamente `backend/prisma/seed.ts` (upserts con nuevos usernames/passwords/perfiles) y la tabla de credenciales de `backend/README.md`. El login sigue siendo por `username` (`auth.service.ts:25`); el formulario de login es genérico ("Usuario") y recibe el email sin cambios.

**Tech Stack:** NestJS + Prisma seed (bcrypt), Docker Compose.

**Spec:** aprobación inline del usuario (mensaje "Sí, lo apruebo. Implementa la opción 1") — mapeo: `admin@healthypets.com`/`admin123` ADMIN; `recepcionista@healthypets.com`/`recep123` RECEPCIONISTA (Lucia Paredes); `veterinario@healthypets.com`/`vet12345` VETERINARIO (Alejandro Martinez, CMVP-1001); `veterinario2@healthypets.com`/`vet12345` VETERINARIO (Valeria Rojas, CMVP-1002); conservar `client_carlos`/`password123` como usuario estructural (dueño de Max/Luna, FK de citas/historial). Referencia de personas: `HD_backend/.../DataInitializer.java:75-126`.

## Global Constraints

- No tocar código de backend/frontend (ni `src/`, ni `app/`): solo `backend/prisma/seed.ts` y `backend/README.md`.
- ⚠️ `docker compose down -v` es **destrucción de datos de prueba locales** — aprobada explícitamente por el usuario; obligatoria antes de re-sembrar (las claves del upsert cambian; con volumen viejo se duplicarían citas/historiales clínicos).
- Hash por usuario con bcrypt cost 10 (hoy todos comparten un hash).
- No hacer commits (no se solicitó).

## Review Focus

- **4 logins exactos:** cada credencial de la tabla debe devolver token (200) vía proxy `localhost:3000/api/auth/login`.
- **Login viejo roto:** `admin`/`password123` (username antiguo) debe devolver 401 tras el re-seed — prueba de que el upsert nuevo tomó el lugar.
- **Integridad referencial:** el seed completo debe correr sin error (citas → historial → vacunaciones siguen referenciando a los vets/recep por `id_user`); verificar servicios=4 y citas/historiales > 0.
- **Perfiles staff:** `SELECT` debe mostrar Lucia Paredes / Alejandro Martinez (CMVP-1001) / Valeria Rojas (CMVP-1002).
- **Suite e2e previa:** `frontend=200 backend=200 direct=200 proxy=200 users>0` debe seguir verde.

---

### Task 1: Actualizar `backend/prisma/seed.ts`

**Files:**
- Modify: `backend/prisma/seed.ts` (bloque de usuarios líneas ~9-65 y perfiles ~70-108)

**Interfaces:**
- Consumes: esquema Prisma existente (User.username unique; Receptionist/Veterinarian upsert por id_user).
- Produce: usuarios `admin@healthypets.com`, `recepcionista@healthypets.com`, `veterinario@healthypets.com`, `veterinario2@healthypets.com`, `client_carlos` — consumidos por los logins del Task 2.

- [ ] **Step 1 (RED): probar que la credencial objetivo aún no existe**

Run: `curl -s -X POST http://localhost:3000/api/auth/login -H "Content-Type: application/json" -d '{"username":"admin@healthypets.com","password":"admin123"}'`
Expected: `401 Invalid credentials`

- [ ] **Step 2: Reemplazar el bloque de users + perfiles del seed**

En `backend/prisma/seed.ts`:
- Reemplazar `const passwordHash = await bcrypt.hash('password123', 10);` por:
  - `adminHash = bcrypt.hash('admin123', 10)`
  - `recepHash = bcrypt.hash('recep123', 10)`
  - `vetHash = bcrypt.hash('vet12345', 10)` (compartido por los 2 vets)
  - `clientHash = bcrypt.hash('password123', 10)`
- Upserts de users (mantener variables `adminUser, vetUser1, vetUser2, recepUser, clientUser` y su orden de uso):
  - `adminUser`: username `'admin@healthypets.com'`, ADMIN/ADMIN, adminHash
  - `vetUser1`: username `'veterinario@healthypets.com'`, WORKER/VETERINARIAN, vetHash
  - `vetUser2`: username `'veterinario2@healthypets.com'`, WORKER/VETERINARIAN, vetHash
  - `recepUser`: username `'recepcionista@healthypets.com'`, WORKER/RECEPTIONIST, recepHash
  - `clientUser`: username `'client_carlos'` sin cambios, clientHash
- Perfiles (mismas claves `id_user`):
  - receptionist: names `'Lucia'`, last_names `'Paredes'`, email `'lucia.paredes@healthypets.com'` (tel se mantiene)
  - vet1: names `'Alejandro'`, last_names `'Martinez'`, number_license `'CMVP-1001'`, email `'alejandro.martinez@healthypets.com'`
  - vet2: names `'Valeria'`, last_names `'Rojas'`, number_license `'CMVP-1002'`, email `'valeria.rojas@healthypets.com'`, specialty `'Dermatology'`

- [ ] **Step 3: Volumen fresco + rebuild + seed**

Run: `docker compose down -v; docker compose up --build -d` (esperar healthy)
Expected: exit 0; logs del backend terminan en `Seeding successfully completed!`

- [ ] **Step 4 (GREEN): los 4 logins devuelven token y el viejo muere**

Run: 4 POSTs con las credenciales de la tabla + 1 con `admin`/`password123`
Expected: los 4 → `"token":"..."`; `admin`/`password123` → 401

- [ ] **Step 5: Verificar perfiles e integridad en la BD**

Run: `docker compose exec -T postgres psql -U postgres -d healthy_pets_db -c "SELECT u.username, u.role, v.names, v.last_names, v.number_license FROM users u LEFT JOIN veterinarians v ON v.id_user=u.id_user UNION ALL SELECT u.username, u.role, r.names, r.last_names, NULL FROM users u JOIN receptionists r ON r.id_user=u.id_user ORDER BY 1;"` y conteos de `services`, `appointments`, `medical_histories`
Expected: usernames nuevos, CMVP-1001/1002, Lucia Paredes; services=4; appointments>0; medical_histories>0

### Task 2: Actualizar tabla de credenciales en `backend/README.md`

**Files:**
- Modify: `backend/README.md:83-89`

**Interfaces:**
- Consumes: credenciales creadas en Task 1.

- [ ] **Step 1 (RED): comprobar que el README aún lista credenciales viejas**

Run: `Select-String backend/README.md -Pattern "vet_alejandro"`
Expected: match encontrado (credencial vieja documentada)

- [ ] **Step 2: Reemplazar la tabla de "Cuentas de Prueba Preconfiguradas"**

Nueva tabla (mantener columna Propósito):

| Rol | Username | Password | Propósito |
| Administrador | `admin@healthypets.com` | `admin123` | Control total del sistema y gestión de usuarios. |
| Veterinario | `veterinario@healthypets.com` | `vet12345` | Consultas, historiales médicos y vacunas. |
| Veterinario | `veterinario2@healthypets.com` | `vet12345` | Cirugías y consultas médicas. |
| Recepcionista | `recepcionista@healthypets.com` | `recep123` | Registro de clientes, mascotas y citas. |
| Cliente | `client_carlos` | `password123` | Portal de autoservicio y carnet de vacunas. |

- [ ] **Step 3 (GREEN): comprobar**

Run: `Select-String backend/README.md -Pattern "admin@healthypets.com"` y `Select-String backend/README.md -Pattern "vet_alejandro"`
Expected: nuevo match presente; viejo ausente

### Task 3: Verificación final

- [ ] **Step 1:** suite e2e `frontend=200 backend=200 direct=200 proxy=200 users=5`
- [ ] **Step 2:** login de las 4 credenciales + 401 del username viejo (regresión)
