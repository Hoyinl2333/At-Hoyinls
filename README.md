# At Hoyinl's

[简体中文](docs/README.zh-CN.md)

At Hoyinl's is a full-stack e-commerce demo built for an end-to-end customer and admin workflow. The stack uses Spring Boot, MySQL, and two Vue 3 frontends, with Docker-based deployment for local development and classroom/demo environments.

## Highlights

- Customer storefront: product browsing, search, cart, checkout, mock payment confirmation, order detail, and receipt confirmation
- Admin console: product management, shipment handling, customer analytics, and sales reports
- Email notifications: outbox-based delivery with retry, designed as best-effort and non-blocking
- Demo-friendly environments: `dev`, `demo`, and `prod` profiles with different operational boundaries

## Live Demo

- Customer: http://43.136.39.211/products
- Admin: http://43.136.39.211/admin/
- Swagger UI: http://43.136.39.211/swagger-ui.html
- MailHog (mainly for local or lightweight testing): http://43.136.39.211:8025
- Demo account: `MyAtHoyinls@outlook.com / MyHoEPassword2025`

Note: the domain `hooo.site` has not completed ICP filing yet, so the demo is currently exposed via IP only.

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
   SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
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

### Docker Demo Deployment

1. Create an environment file:

   ```bash
   cp .env.example .env
   ```

2. Set at least `JWT_SECRET` and `MYSQL_ROOT_PASSWORD` in `.env`.

3. Build and start the demo stack:

   ```bash
   docker compose -f docker-compose.prod.yml up -d --build
   ```

4. Open:
   - Customer: `http://<VPS_IP>/`
   - Admin: `http://<VPS_IP>/admin/`
   - Swagger UI: `http://<VPS_IP>/swagger-ui.html`
   - MailHog: `http://<VPS_IP>:8025`

For classroom demos, prefer `SPRING_PROFILES_ACTIVE=demo`. The `demo` profile enables seeded admin access and mock payment confirmation. Those capabilities must stay disabled in `prod`.

## Demo Flow

Register or sign in, browse and search products, add items to the cart, place an order, confirm payment in demo mode, ship from the admin console, then inspect the order and shipment status on the customer side. In the demo environment, email notifications are sent through real SMTP; local development uses MailHog by default.

## Project Layout

```text
.
├── src/                  # Spring Boot backend
├── frontend-customer/    # Customer-facing Vue app
├── frontend-admin/       # Admin Vue app
├── docs/                 # Public project documentation
├── deploy/               # Nginx and deployment assets
└── docker-compose*.yml   # Local and demo deployment entrypoints
```

## Documentation

| Topic | File |
| --- | --- |
| Chinese README | [docs/README.zh-CN.md](docs/README.zh-CN.md) |
| Deployment and configuration | [docs/deploy.md](docs/deploy.md) |
| API contract | [docs/openapi.yaml](docs/openapi.yaml) |
| Architecture notes | [docs/architecture.md](docs/architecture.md) |
| Data model and migrations | [docs/data-model.md](docs/data-model.md) |

## Current Trade-Offs

- Product images currently use `imageUrl` only; upload and managed storage are not implemented yet
- Local email testing defaults to MailHog; demo or integration environments should be configured with real SMTP
- Customer journey analytics are recorded in best-effort mode, so failures should not block the main transaction path
