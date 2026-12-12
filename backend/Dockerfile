FROM node:20-alpine

RUN apk add --no-cache openssl postgresql16 postgresql16-client su-exec

WORKDIR /app

COPY package*.json ./
COPY prisma ./prisma/

RUN npm install

COPY . .

RUN npx prisma generate && npm run build

RUN printf '#!/bin/sh\n\
if [ -z "$DATABASE_URL" ]; then\n\
  echo "Initializing PostgreSQL 16 instance..."\n\
  mkdir -p /run/postgresql /var/lib/postgresql/data\n\
  chown -R postgres:postgres /run/postgresql /var/lib/postgresql/data\n\
  if [ ! -f /var/lib/postgresql/data/PG_VERSION ]; then\n\
    su-exec postgres initdb -D /var/lib/postgresql/data\n\
  fi\n\
  su-exec postgres pg_ctl -D /var/lib/postgresql/data -l /tmp/pg.log start\n\
  sleep 2\n\
  su-exec postgres psql -tc "SELECT 1 FROM pg_database WHERE datname = '\''healthy_pets_db'\''" | grep -q 1 || su-exec postgres psql -c "CREATE DATABASE healthy_pets_db;"\n\
  export DATABASE_URL="postgresql://postgres@127.0.0.1:5432/healthy_pets_db?schema=public"\n\
fi\n\
echo "Applying Prisma schema and seeding database..."\n\
npx prisma db push --accept-data-loss\n\
npm run prisma:seed || true\n\
echo "Starting Healthy Pets NestJS API on port ${PORT:-8080}..."\n\
exec node dist/main\n' > /app/entrypoint.sh && chmod +x /app/entrypoint.sh

ENV PORT=8080
EXPOSE 8080

CMD ["/app/entrypoint.sh"]
