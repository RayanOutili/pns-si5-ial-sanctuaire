# les simulateurs des capteurs pour lancer la démo avec docker seul
FROM node:22-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev
COPY *.js ./
USER node
# par défaut le scénario de démo et n'importe quel simulateur avec docker compose run
CMD ["node", "scenario.js"]
