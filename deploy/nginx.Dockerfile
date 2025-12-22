FROM node:20-alpine AS customer-build
WORKDIR /app
COPY frontend-customer/package.json frontend-customer/package-lock.json* ./
RUN npm ci
COPY frontend-customer/ .
ENV VITE_API_BASE_URL=
ENV VITE_BASE=/
RUN npm run build

FROM node:20-alpine AS admin-build
WORKDIR /app
COPY frontend-admin/package.json frontend-admin/package-lock.json* ./
RUN npm ci
COPY frontend-admin/ .
ENV VITE_API_BASE_URL=
ENV VITE_BASE=/admin/
RUN npm run build

FROM nginx:1.27-alpine
COPY deploy/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=customer-build /app/dist /usr/share/nginx/html
COPY --from=admin-build /app/dist /usr/share/nginx/html/admin

