# TrackDesk

A customer support ticket management REST API built with Java and Spring Boot, with observability built in from the start — every meaningful action is instrumented with Micrometer metrics that feed a local Prometheus + Grafana dashboard.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17+ |
| Framework | Spring Boot 3.2 |
| Database | H2 in-memory (zero install) |
| Metrics | Micrometer + Prometheus |
| Dashboard | Grafana |
| Testing | JUnit 5, Mockito, MockMvc |
| Coverage | JaCoCo (80%+ enforced) |
| API Docs | SpringDoc / Swagger UI |
| Build | Maven |

## Features

- **Customer management** — full CRUD with email uniqueness validation
- **Ticket management** — full CRUD, filter by status or customer, automatic resolution tracking
- **Observability** — custom Micrometer counters (tickets created, tickets resolved, lookup misses) + a timer for status queries, all scraped by Prometheus
- **Input validation** — Jakarta Validation on all request bodies; meaningful 400 responses
- **Swagger UI** — live API documentation at `/swagger-ui.html`
- **Code coverage** — JaCoCo enforces 80%+ instruction coverage; report generated at `target/site/jacoco/index.html`
- **Seed data** — 3 customers and 6 tickets pre-loaded on startup

## Getting Started

### Prerequisites

- Java 17 or higher
- (Optional) Prometheus and Grafana via Homebrew for the dashboard

### Run the App

```bash
./mvnw spring-boot:run
```

### Run Tests

```bash
# Run tests only
./mvnw clean test

# Run tests + generate JaCoCo coverage report
./mvnw clean verify
```

All 41 tests pass (unit, integration, metrics). Coverage report: `target/site/jacoco/index.html`

### Key URLs

| URL | Description |
|---|---|
| `http://localhost:8080/swagger-ui.html` | Swagger UI — browse and try all endpoints |
| `http://localhost:8080/h2-console` | H2 database console (JDBC URL: `jdbc:h2:mem:trackdeskdb`) |
| `http://localhost:8080/actuator/prometheus` | Raw Prometheus metrics |
| `http://localhost:9090` | Prometheus UI |
| `http://localhost:3000` | Grafana (admin / admin) |

## API Overview

### Customers — `/api/customers`

| Method | Path | Description |
|---|---|---|
| GET | `/api/customers` | List all customers |
| GET | `/api/customers/{id}` | Get customer by ID |
| POST | `/api/customers` | Create a customer |
| PUT | `/api/customers/{id}` | Update a customer |
| DELETE | `/api/customers/{id}` | Delete a customer |

**Customer request body:**
```json
{
  "name": "Alice Johnson",
  "email": "alice@example.com",
  "phone": "555-0101"
}
```

### Tickets — `/api/tickets`

| Method | Path | Description |
|---|---|---|
| GET | `/api/tickets` | List all tickets |
| GET | `/api/tickets/{id}` | Get ticket by ID |
| GET | `/api/tickets/customer/{customerId}` | Tickets for a customer |
| GET | `/api/tickets/status/{status}` | Filter by status |
| POST | `/api/tickets` | Create a ticket |
| PUT | `/api/tickets/{id}` | Update a ticket |
| DELETE | `/api/tickets/{id}` | Delete a ticket |

**Ticket request body:**
```json
{
  "title": "Login issue",
  "description": "Cannot log into account",
  "status": "OPEN",
  "priority": "HIGH",
  "customerId": 1
}
```

Valid `status` values: `OPEN`, `IN_PROGRESS`, `RESOLVED`
Valid `priority` values: `LOW`, `MEDIUM`, `HIGH`
Defaults when omitted: `status=OPEN`, `priority=MEDIUM`

## Prometheus + Grafana Setup

```bash
brew install prometheus grafana
brew services start prometheus
brew services start grafana
```

Edit your Prometheus config file and add TrackDesk as a scrape target:

- **Apple Silicon:** `/opt/homebrew/etc/prometheus.yml`
- **Intel Mac:** `/usr/local/etc/prometheus.yml`

```yaml
global:
  scrape_interval: 5s

scrape_configs:
  - job_name: 'prometheus'
    static_configs:
      - targets: ['localhost:9090']

  - job_name: 'trackdesk'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8080']
```

```bash
brew services restart prometheus
```

### Grafana Dashboard Panels

Open `http://localhost:3000`, add Prometheus as a data source (`http://localhost:9090`), then create panels with:

| Panel | PromQL |
|---|---|
| HTTP Request Rate | `rate(http_server_requests_seconds_count{job="trackdesk"}[1m])` |
| p95 Latency by Endpoint | `histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket{job="trackdesk"}[1m])) by (le, uri))` |
| Error Rate (4xx + 5xx) | `rate(http_server_requests_seconds_count{job="trackdesk", status=~"4..\|5.."}[1m])` |
| Tickets Created vs Resolved | `trackdesk_tickets_created_total` / `trackdesk_tickets_resolved_total` |
| Customer Lookup Misses | `trackdesk_customers_not_found_total` |

### Generate Traffic

```bash
# With the app running:
ab -n 300 -c 10 http://localhost:8080/api/tickets
ab -n 200 -c 10 http://localhost:8080/api/customers
ab -n 100 -c 5  http://localhost:8080/api/tickets/status/OPEN
ab -n 100 -c 5  http://localhost:8080/api/tickets/9999   # generates 404s
```

## Project Structure

```
src/main/java/com/karanbir/trackdesk/
├── TrackdeskApplication.java
├── model/          Customer, Ticket, TicketStatus (enum), TicketPriority (enum)
├── repository/     CustomerRepository, TicketRepository
├── service/        CustomerService/Impl, TicketService/Impl
├── controller/     CustomerController, TicketController
├── dto/            CustomerRequest/Response, TicketRequest/Response
└── exception/      ResourceNotFoundException, GlobalExceptionHandler

src/test/java/com/karanbir/trackdesk/
├── service/        CustomerServiceTest, TicketServiceTest       (Mockito unit tests)
├── controller/     CustomerControllerTest, TicketControllerTest (MockMvc slice tests)
└── metrics/        MetricsIntegrationTest                       (full Spring context)
```
