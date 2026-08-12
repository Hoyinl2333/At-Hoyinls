# At Hoyinl's

[简体中文](docs/README.zh-CN.md)

At Hoyinl's is a full-stack e-commerce application built for an end-to-end customer and admin workflow. The stack uses Spring Boot, MySQL, and two Vue 3 frontends, with Docker-based deployment for local development and product deployment.

## Highlights

- Customer storefront: product browsing, search, cart, checkout, payment confirmation, order detail, and receipt confirmation
- Admin console: product management, shipment handling, customer analytics, and sales reports
- Email notifications: outbox-based delivery with retry, designed as best-effort and non-blocking
- Environment profiles: `dev` for local development, `prod` for deployment

## Live Deployment

- Customer: http://43.136.39.211/products
- Admin: http://43.136.39.211/admin/
- Swagger UI: http://43.136.39.211/swagger-ui.html
- MailHog (mainly for local or lightweight testing): http://43.136.39.211:8025
- Admin account: `MyAtHoyinls@outlook.com / MyAtHoyinlsPassword2025`

Note: the domain `hooo.site` has not completed ICP filing yet, so the deployment is currently exposed via IP only.

## Architecture At A Glance

- Backend: Spring Boot, JWT authentication, Flyway migrations, MySQL
- Frontend: Vue 3 with separate `frontend-customer` and `frontend-admin` applications, plus Element Plus
- API contract: `docs/openapi.yaml` is the source of truth for `/api/v1`
- Notifications: email outbox table with scheduled retry, without introducing a message queue

## Quick Start

### Local Development

1. Start dependencies:

   ```bash
   docker compose up -d
   ```

2. Start the backend:

   ```bash
   set -a; source .env; set +a; SPRING_PROFILES_ACTIVE=dev MYSQL_HOST=localhost MAIL_HOST=localhost ./mvnw spring-boot:run
   ```

3. Start the customer frontend:

   ```bash
   cd frontend-customer
   npm install
   npm run dev
   ```

4. Start the admin frontend:

   ```bash
   cd frontend-admin
   npm install
   npm run dev
   ```

5. Optional production builds:

   ```bash
   cd frontend-customer && npm run build
   cd frontend-admin && npm run build
   ```

If the backend does not run on port `8080`, configure `VITE_PROXY_TARGET` or `VITE_API_BASE_URL` for the frontend apps.

### Docker Product Deployment

1. Create an environment file:

   ```bash
   cp .env.example .env
   ```

2. Set at least `JWT_SECRET` and `MYSQL_ROOT_PASSWORD` in `.env`.

3. Build and start the product stack:

   ```bash
   docker compose -f docker-compose.prod.yml up -d --build
   ```

4. Open:
   - Customer: `http://<VPS_IP>/`
   - Admin: `http://<VPS_IP>/admin/`
   - Swagger UI: `http://<VPS_IP>/swagger-ui.html`
   - MailHog: `http://<VPS_IP>:8025`

## Product Flow

Register or sign in, browse and search products, add items to the cart, place an order, confirm payment, ship from the admin console, then inspect the order and shipment status on the customer side. Local development uses MailHog by default; product deployment should use SMTP configured from `.env`.

## Project Layout

```text
.
├── src/                  # Spring Boot backend
├── frontend-customer/    # Customer-facing Vue app
├── frontend-admin/       # Admin Vue app
├── docs/                 # Public project documentation
├── deploy/               # Nginx and deployment assets
└── docker-compose*.yml   # Local and product deployment entrypoints
```

## Documentation

| Topic | File |
| --- | --- |
| Deployment and configuration | [docs/deploy.md](docs/deploy.md) |
| Environment variables and profiles | [docs/configuration.md](docs/configuration.md) |
| Testing and verification | [docs/testing.md](docs/testing.md) |
| API contract | [docs/openapi.yaml](docs/openapi.yaml) |
| Architecture notes | [docs/architecture.md](docs/architecture.md) |
| Data model and migrations | [docs/data-model.md](docs/data-model.md) |

## Current Trade-Offs

- Product images currently use `imageUrl` only; upload and managed storage are not implemented yet
- Local email testing defaults to MailHog; product deployment should be configured with real SMTP
- Non-critical customer interaction analytics are recorded on a best-effort basis and never block user actions. Critical conversion events, including order creation and payment completion, are derived from durable backend records.