# Construit depuis la racine du répo : docker compose passe le contexte « . »
# pour que l'image embarque aussi les schémas du dossier contrats

# Étape de build : compile le TypeScript
FROM node:22-alpine AS build
WORKDIR /app
COPY telemetrie/package.json telemetrie/package-lock.json ./
RUN npm ci
COPY telemetrie/tsconfig.json telemetrie/tsconfig.build.json telemetrie/nest-cli.json ./
COPY telemetrie/src ./src
RUN npm run build

# Image finale : seulement le code compilé, les dépendances de production et les contrats
FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
ENV CONTRACTS_DIR=/app/contrats
COPY telemetrie/package.json telemetrie/package-lock.json ./
RUN npm ci --omit=dev
COPY --from=build /app/dist ./dist
COPY contrats ./contrats
USER node
EXPOSE 3000
CMD ["node", "dist/main.js"]
