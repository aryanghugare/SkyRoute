# SkyRoute ✈️

A multi-airline flight booking platform built as Java microservices. Travelers search flights, pick seats and add-ons, pay with Razorpay and get e-tickets. Airlines manage their aircraft, flights, schedules, seat maps, fares and add-ons. System admins approve airlines and manage cities and airports.

The booking and payment steps run as an event-driven **saga over Apache Kafka**, every service-to-service call is protected by a **circuit breaker**, and each service owns its own **PostgreSQL** database.

> 🚧 **Work in progress**: being built step by step. See [Build status](#build-status) for what works today.

---

## Contents
1. [Features](#features)
2. [Architecture](#architecture)
3. [Services](#services)
4. [Booking and payment flow](#booking-and-payment-flow)
5. [Kafka events](#kafka-events)
6. [Security and roles](#security-and-roles)
7. [Tech stack](#tech-stack)
8. [Engineering extensions](#engineering-extensions)
9. [Build status](#build-status)
10. [Getting started](#getting-started)
11. [Configuration](#configuration)
12. [Project structure](#project-structure)

---

## Features

### Travelers
- **Flight search** with filters: route, date, passengers, cabin class, airline, alliance, price range, departure/arrival time window, maximum duration, sorting by price / departure / duration
- **Seat selection** on a cabin seat map (window, aisle, middle, extra legroom) with live availability
- **Add-ons:** meals, travel insurance and other ancillaries
- **Booking** for multiple passengers, with **Razorpay** checkout and payment verification
- **E-tickets** with a unique ticket number per passenger, downloadable as PDF
- **Confirmation email** (HTML): flight details, passengers, ticket numbers, fare breakdown, baggage allowance, fare benefits and payment receipt
- **Booking history** and profile

### Airlines
- Airline registration and profile; status lifecycle (pending → active → suspended / banned)
- **Aircraft** with seat capacities
- **Flights**, recurring **schedules** and **flight instances** (specific departures with terminal, gate and status)
- **Seat maps** per aircraft and cabin class
- **Fares** per cabin class with a benefit matrix (refund, date change, lounge, meals, priority boarding) and **fare rules**
- **Baggage policies** (cabin and check-in)
- **Meals**, **insurance products** and an **ancillary catalogue**, assigned per flight and cabin
- **Booking analytics** (daily and monthly bookings and revenue)
- **Audit log**: every booking, payment result, cancellation, refund due and used ticket, with time and person

### System admins
- Approve, suspend and ban airlines
- Manage **cities** and **airports** (IATA codes, time zones, coordinates)
- Platform dashboards

---

## Architecture

```mermaid
flowchart TB
    client["React web app"] -->|HTTPS| gw["API Gateway<br/>JWT check · routing · CORS · fallbacks"]

    gw --> user["user-service"]
    gw --> loc["location-service"]
    gw --> core["airline-core-service"]
    gw --> ops["flight-ops-service"]
    gw --> seat["seat-service"]
    gw --> price["pricing-service"]
    gw --> anc["ancillary-service"]
    gw --> book["booking-service"]
    gw --> pay["payment-service"]

    book -. Feign .-> ops
    book -. Feign .-> seat
    book -. Feign .-> price
    book -. Feign .-> anc
    book -. Feign .-> pay
    ops -. Feign .-> core
    ops -. Feign .-> loc
    seat -. Feign .-> core
    ops <-. Feign .-> seat
    ops -. Feign .-> price

    pay -- "payment.completed / payment.failed" --> kafka[("Apache Kafka")]
    book -- "booking.confirmed" --> kafka
    ops -- "flight-instance-created" --> kafka
    kafka --> book
    kafka --> seat
    kafka --> notif["notification-service<br/>email"]

    pay --> rzp["Razorpay"]

    subgraph platform["Platform"]
        reg["Service Registry (Eureka)"]
        cfg["Config Server (config-repo)"]
        redis[("Redis<br/>cache · seat holds · token blacklist")]
        pg[("PostgreSQL<br/>one database per service")]
    end
```

- **API Gateway** is the single entry point. It validates the JWT and forwards the user's id, email and role to services as headers.
- **Service Registry (Eureka)** lets services find each other by name; the gateway and Feign clients resolve addresses through it.
- **Config Server** serves every service's configuration from [`config-repo/`](config-repo).
- **Synchronous calls** use OpenFeign with Resilience4j circuit breakers and a fallback for every client.
- **Asynchronous steps** (payment → booking → seats and notifications) use Kafka events.

---

## Services

| Service | Port | Database | Kafka | Responsibility |
|---|---|---|---|---|
| service-registry | 8761 | — | — | Eureka service discovery |
| config-server | 8888 | — | — | Central configuration from `config-repo/` |
| api-gateway | 8080 | — | — | Routing, JWT validation, CORS, circuit-breaker fallbacks, logout (Redis token blacklist) |
| user-service | 8081 | `skyroute_user` | — | Sign-up, login, JWT, profiles, roles |
| location-service | 8082 | `skyroute_location` | — | Cities and airports (IATA, time zone, coordinates) |
| airline-core-service | 8083 | `skyroute_airline_core` | — | Airlines and their lifecycle, aircraft |
| flight-ops-service | 8084 | `skyroute_flight_ops` | producer | Flights, schedules, flight instances, flight search |
| seat-service | 8085 | `skyroute_seat` | consumer | Cabin classes, seat maps, seats per flight instance, seat holds in Redis |
| pricing-service | 8086 | `skyroute_pricing` | — | Fares, fare rules, baggage policies |
| ancillary-service | 8087 | `skyroute_ancillary` | — | Ancillaries, meals, insurance, per-flight assignments |
| booking-service | 8088 | `skyroute_booking` | producer + consumer | Bookings, passengers, tickets, analytics |
| payment-service | 8089 | `skyroute_payment` | producer | Razorpay orders, payment verification |
| notification-service | 8090 | — | consumer | Booking confirmation email |

### Main entities

| Service | Entities |
|---|---|
| user | User |
| location | City, Airport |
| airline-core | Airline, Aircraft |
| flight-ops | Flight, FlightSchedule, FlightInstance |
| seat | CabinClass, SeatMap, Seat, SeatInstance |
| pricing | Fare, FareRules, BaggagePolicy |
| ancillary | Ancillary, Meal, FlightMeal, InsuranceCoverage, FlightCabinAncillary |
| booking | Booking, Passenger, Ticket, AuditEntry |
| payment | Payment |

---

## Booking and payment flow

```mermaid
sequenceDiagram
    autonumber
    actor T as Traveler
    participant GW as API Gateway
    participant B as booking-service
    participant P as payment-service
    participant K as Kafka
    participant S as seat-service
    participant N as notification-service

    T->>GW: POST /api/bookings (flight, fare, seats, add-ons, passengers)
    GW->>B: forward with user headers
    B->>B: validate flight, seats, fare, add-ons (Feign)
    B->>B: save booking as PENDING for 15 minutes
    B-->>T: booking with the total price
    T->>B: POST /api/bookings/{id}/payment
    B->>P: open Razorpay order
    P-->>T: order details for Razorpay checkout
    T->>P: POST /api/payments/verify (payment id, order id, signature)
    P->>P: verify Razorpay signature
    P->>K: payment.completed
    K->>B: payment.completed
    B->>B: booking CONFIRMED, tickets issued
    B->>K: booking.confirmed
    K->>S: mark seats BOOKED
    K->>N: send confirmation email
```

If the payment fails, payment-service publishes `payment.failed` and booking-service marks the booking as failed so the seats are not kept.

### When the payment arrives late

A traveler can pay in the last second, or succeed after a failed attempt. By then the seats may be free again, or already sold to someone else. booking-service therefore locks the departure, checks the seats again and then:

| Situation | Result |
|---|---|
| Booking still open | Confirmed |
| Expired or failed, seats still free | Confirmed |
| Expired or failed, a seat was sold to someone else | Not confirmed, marked as **refund due** |
| Cancelled by the traveler, or the flight has left | Not confirmed, marked as **refund due** |

The refund itself is not automatic yet. The airline finds these bookings with `GET /api/bookings/airline/audit?action=REFUND_DUE`.

### Audit log

Every change of a booking adds an entry with the action, the time and who did it (empty for SkyRoute itself). The entry is saved in the same transaction as the change, so there is no change without its entry, and the code has no way to edit or delete one. `GET /api/bookings/{id}/history` shows it for one booking.

### Flight search
1. The gateway routes `GET /api/flights/search` to flight-ops-service.
2. Airline and alliance filters are resolved through airline-core-service.
3. Flight instances are filtered in the database with JPA Specifications (airports, date, duration, time window). seat-service then tells in **one batch call** which of them still have enough free seats in the chosen cabin.
4. The cheapest fare for every result is fetched from pricing-service in **one batch call**, then the price filter and sorting are applied. If pricing-service is down, flights are still shown, without prices.

---

## Kafka events

| Topic | Producer | Consumers | Effect |
|---|---|---|---|
| `flight-instance-created` | flight-ops-service | seat-service | Creates the seats for a new departure from its seat map |
| `payment.completed` | payment-service | booking-service | Confirms the booking and issues tickets |
| `payment.failed` | payment-service | booking-service | Marks the booking as failed |
| `booking.confirmed` | booking-service | seat-service, notification-service | Marks seats as booked; sends the confirmation email |

Each consumer uses its own consumer group, so every service gets its own copy of each event. An event that still fails after 3 retries moves to a dead-letter topic (`<topic>-dlt`), so it is not lost and does not block the others. Handling the same event twice does not change a booking or a seat a second time.

---

## Security and roles

| Role | Can do |
|---|---|
| `ROLE_CUSTOMER` | Search flights, book, pay, view own bookings and tickets |
| `ROLE_AIRLINE_OWNER` | Manage their own airline's aircraft, flights, schedules, seat maps, fares and add-ons; see their bookings |
| `ROLE_SYSTEM_ADMIN` | Approve / suspend / ban airlines; manage cities and airports |

1. `POST /auth/login` returns a JWT (token id, user id, email, role, expiry).
2. The client sends `Authorization: Bearer <token>`.
3. The gateway checks the signature and expiry and forwards `X-User-Id`, `X-User-Email` and `X-User-Role` to the services.
4. Services check roles again for protected actions. `POST /auth/logout` adds the token's id to a Redis blacklist until it expires.
5. Nobody can sign up as a system admin: user-service creates the first one from `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

---

## Tech stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Cloud 2025.1 (Eureka, Config Server, Gateway, OpenFeign) |
| Resilience | Resilience4j circuit breakers with fallbacks |
| Security | Spring Security, JWT (jjwt), BCrypt |
| Data | PostgreSQL 16 (database per service), Spring Data JPA, JPA Specifications |
| Messaging | Apache Kafka 4 (KRaft, no ZooKeeper) |
| Cache | Redis (caching, seat holds, token blacklist) |
| Payments | Razorpay |
| Notifications | JavaMail + Thymeleaf HTML templates (Mailpit for local development) |
| Frontend | React 19, Vite, Redux Toolkit with RTK Query, React Router, Tailwind CSS 4, Radix UI, Formik + Yup, Vitest + Testing Library |
| DevOps | Docker, Docker Compose, GitHub Actions |

---

## Engineering extensions

What makes booking safe under load.

Done:

- **No double-booking:** while a traveler pays, the seats are held in Redis. Taking the seats of a booking is one Lua script, so a booking gets all of its seats or none, and a hold ends by itself when the 15 minutes to pay are over. The database still decides: booking-service locks the departure (`pg_advisory_xact_lock`) and checks the seats inside the same transaction, and a seat row has a version (`@Version`), so two changes at the same moment cannot both win. If Redis is down, booking goes on with the database alone. Two tests send 500 requests for the same seat at the same moment, one against a real Redis and one against a real PostgreSQL with the holds switched off: exactly one request gets the seat. Both use Testcontainers and are skipped on a machine without Docker.

Planned:

- **Idempotent payments:** Razorpay verification and webhooks that can be retried or delivered twice without confirming a booking twice (signature check, event de-duplication).
- **Transactional outbox:** database changes and their Kafka events cannot get out of step.
- **Tests:** integration tests with Testcontainers (PostgreSQL, Kafka, Redis) and CI with GitHub Actions.
- **Measured numbers:** load test of a fare-sale surge (many users, one flight), with search and booking latency.

Results will be added here only once they are implemented and measured.

---

## Build status

- [x] Repository setup, parent POM and modules, Docker Compose for PostgreSQL, Kafka, Redis and Mailpit
- [x] Service registry, config server, common library, API gateway
- [x] user-service, location-service
- [x] airline-core-service
- [x] flight-ops-service: flights, schedules, departures and search with prices
- [x] seat-service: cabin classes, seat maps, seats per departure and availability
- [x] pricing-service: fares, fare rules and baggage policies
- [x] ancillary-service: extras catalogue, meals, insurance coverage and what each flight and cabin offers
- [x] booking-service: bookings with passengers, seats and add-ons, tickets, airline statistics
- [x] payment-service: Razorpay orders and signature check
- [x] Booking saga end to end with late payments and audit log, notification-service, one Swagger page, Postman collection
- [x] Frontend: accounts, flight search with filters and fare details, airline registration
- [x] Frontend: booking with seat map and extras, Razorpay checkout, e-ticket PDF, my bookings and profile
- [x] Frontend: airline dashboard with aircraft, cabins and seat maps, flights, fares, schedules and departures, meals, extras with insurance, sales and audit log
- [x] Frontend: admin dashboard with airline approval, cities and airports
- [x] Seat holds in Redis, and 500 requests at once for one seat as a test
- [ ] Idempotent payments, transactional outbox, integration tests and CI
- [ ] Docker images for the whole stack, measured numbers, diagrams and demo

---

## Getting started

### Prerequisites
- Java 21
- Docker with Docker Compose
- Node.js 22+ (for the web app)

Maven is not required: use the included Maven wrapper (`./mvnw`).

### Start the infrastructure

```bash
cp docker/.env.example docker/.env      # then set your own passwords and JWT_SECRET
docker compose -f docker/docker-compose.yml --env-file docker/.env up -d
```

This starts PostgreSQL (with one database per service), Kafka, Redis and Mailpit.

| Container | Address on your machine |
|---|---|
| PostgreSQL | `localhost:5450` |
| Kafka | `localhost:9095` |
| Redis | `localhost:6380` |
| Mailpit inbox | http://localhost:8026 (SMTP on `localhost:1026`) |

These ports are chosen so they do not clash with a local PostgreSQL, Redis or Kafka already running on the default ports.

### Build

```bash
./mvnw clean verify
```

### Run the services

Run each one in its own terminal, from the repository root and in this order. Wait until the config server is up before starting the others.

```bash
set -a; source docker/.env; set +a      # in every terminal: loads the secrets

java -jar cloud/service-registry/target/service-registry-0.0.1-SNAPSHOT.jar
java -jar cloud/config-server/target/config-server-0.0.1-SNAPSHOT.jar
java -jar cloud/api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar
java -jar services/user-service/target/user-service-0.0.1-SNAPSHOT.jar
java -jar services/location-service/target/location-service-0.0.1-SNAPSHOT.jar
java -jar services/airline-core-service/target/airline-core-service-0.0.1-SNAPSHOT.jar
java -jar services/flight-ops-service/target/flight-ops-service-0.0.1-SNAPSHOT.jar
java -jar services/seat-service/target/seat-service-0.0.1-SNAPSHOT.jar
java -jar services/pricing-service/target/pricing-service-0.0.1-SNAPSHOT.jar
java -jar services/ancillary-service/target/ancillary-service-0.0.1-SNAPSHOT.jar
java -jar services/booking-service/target/booking-service-0.0.1-SNAPSHOT.jar
java -jar services/payment-service/target/payment-service-0.0.1-SNAPSHOT.jar
java -jar services/notification-service/target/notification-service-0.0.1-SNAPSHOT.jar
```

The API is then at http://localhost:8080 and the Eureka dashboard at http://localhost:8761. Confirmation emails arrive in Mailpit at http://localhost:8026. A new service can take up to a minute to become reachable through the gateway.

```bash
curl -X POST localhost:8080/auth/signup -H 'Content-Type: application/json' \
  -d '{"fullName":"Asha Rao","email":"asha@example.com","password":"secret-123","role":"ROLE_CUSTOMER"}'
```

### Run the web app

```bash
cd frontend
npm install
npm run dev          # http://localhost:5173
```

It talks to the gateway at http://localhost:8080; set `VITE_API_URL` in `frontend/.env.local` for another address (see [`frontend/.env.example`](frontend/.env.example)). The gateway only accepts browsers from the addresses in `CORS_ALLOWED_ORIGINS`. `npm test` runs the tests, `npm run lint` checks the code.

### Try the API

**Swagger:** http://localhost:8080/swagger-ui.html shows every service on one page (choose it at the top right). Log in with `POST /auth/login` in user-service and paste the token under **Authorize**.

**Postman:** import [`postman/SkyRoute.postman_collection.json`](postman/SkyRoute.postman_collection.json). It calls every endpoint as one story, from registering an airline to the used ticket, and checks each answer. Set `adminEmail`, `adminPassword` and `razorpayKeySecret` (the Razorpay **test** secret) as in `docker/.env`; without the secret the payment steps are skipped. It creates new test data on every run. From the command line:

```bash
npx newman run postman/SkyRoute.postman_collection.json --env-var adminEmail="$ADMIN_EMAIL" \
  --env-var adminPassword="$ADMIN_PASSWORD" --env-var razorpayKeySecret="$RAZORPAY_KEY_SECRET"
```

---

## Configuration

All secrets come from environment variables (see [`docker/.env.example`](docker/.env.example)); none are committed.

| Variable | Used by | Purpose |
|---|---|---|
| `DB_USERNAME`, `DB_PASSWORD` | all services with a database | PostgreSQL credentials |
| `JWT_SECRET` | api-gateway, user-service | HS256 signing key (32+ bytes) |
| `JWT_EXPIRATION` | user-service | Token lifetime (default `12h`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | user-service | First system admin, created on startup if missing |
| `CORS_ALLOWED_ORIGINS` | api-gateway | Frontend addresses (default `http://localhost:5173`) |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | payment-service | Razorpay **test** keys (`rzp_test_…`) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_AUTH`, `MAIL_STARTTLS`, `MAIL_FROM` | notification-service | Mail server and sender (defaults to local Mailpit) |
| `API_DOCS_ENABLED` | all | `false` switches Swagger off (default `true`) |

---

## Project structure

```
SkyRoute/
├── pom.xml                  # parent POM: versions for every module
├── common-lib/              # shared DTOs, enums, Kafka events, exceptions
├── cloud/
│   ├── service-registry/    # Eureka
│   ├── config-server/       # serves config-repo/
│   └── api-gateway/         # routing, JWT, CORS, fallbacks
├── services/
│   ├── user-service/
│   ├── location-service/
│   ├── airline-core-service/
│   ├── flight-ops-service/
│   ├── seat-service/
│   ├── pricing-service/
│   ├── ancillary-service/
│   ├── booking-service/
│   ├── payment-service/
│   └── notification-service/
├── config-repo/             # one YAML file per service
├── docker/                  # Docker Compose and init scripts
├── postman/                 # runnable API collection
└── frontend/                # React app
```

