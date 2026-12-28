# ==============================================================================
# EduCloud Frontend — Multi-stage Dockerfile (Node 20 build -> Nginx static)
# ==============================================================================

# --- Stage 1: Build React + Vite production bundle ---
FROM node:20-alpine AS build
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# Same-origin relative API path by default (proxied by edge Nginx)
ARG VITE_API_BASE_URL=/api/v1
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL

RUN npm run build

# --- Stage 2: Lightweight Nginx static server ---
FROM nginx:1.27-alpine AS runtime

COPY nginx-spa.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=20s --timeout=3s --start-period=10s --retries=3 \
    CMD wget -qO- http://localhost/healthz || exit 1

CMD ["nginx", "-g", "daemon off;"]
