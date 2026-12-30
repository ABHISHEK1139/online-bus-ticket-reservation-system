# KL Bus Reservation — Frontend

React (Vite) single-page app for the Online Bus Ticket Reservation System.
It talks to the Spring Boot microservices through the API Gateway
(default `http://localhost:8080`).

Student: Abhishek Kumar (2300033822), Batch 3.

## Prerequisites

- Node.js 18+ (developed with Node 24) and npm
- Backend services running, with the API Gateway on port 8080
  (see the root README for how to start the microservices)

## Run in development

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173

## Build for production

```bash
npm run build     # output in dist/
npm run preview   # serve the production build locally
```

## Configuration

| Environment variable | Default                 | Purpose              |
| -------------------- | ----------------------- | -------------------- |
| `VITE_API_URL`       | `http://localhost:8080` | API Gateway base URL |

Example: `VITE_API_URL=http://localhost:8080 npm run dev`
(or put it in a `.env` file in this folder).

## Demo accounts (seeded by auth-service)

| Role      | Email         | Password |
| --------- | ------------- | -------- |
| Passenger | demo@klu.in   | demo123  |
| Admin     | admin@klu.in  | admin123 |

The admin account additionally sees the **Admin** panel for managing
buses, operators, routes and schedules.

## Pages

- `/` — Search buses (source, destination, date)
- `/results` — Matching schedules
- `/login`, `/register` — Authentication (JWT stored in localStorage)
- `/seats/:scheduleId` — Seat map + passenger details
- `/payment` — Mock payment (UPI / Card / Net Banking)
- `/my-bookings` — Booking history, cancel, view ticket
- `/ticket/:bookingId` — Printable e-ticket with PNR
- `/profile` — Passenger profile
- `/admin` — Admin CRUD (ADMIN role only)

## Tech

React 18, Vite 6, react-router-dom 6, axios. Plain CSS in `src/index.css`
(no UI framework).
