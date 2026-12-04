# EventMS — Event Registration & QR-Based Attendance Management System

A full-stack **Event Registration and QR-Based Attendance Management System** built with **Spring Boot 3**, **Spring Security**, **Spring Data JPA / Hibernate**, **MySQL**, and **HTML5 / CSS3 / Vanilla JavaScript**.

---

## 1. Key Features

### Public / Student Experience (No Account Required)
- Browse upcoming events and filter by status (`OPEN`, `FULL`, `CLOSED`) or search by name/venue.
- View detailed event schedule, venue, and live seat availability.
- Register for events with backend validation, duplicate prevention (email & mobile per event), and concurrency-safe capacity locking.
- Receive an instant **Digital QR Entry Pass** containing a cryptographically random 256-bit token (never raw personal data).
- Download the QR pass as **PNG** or **PDF**.
- Retrieve ticket status anytime via `My Ticket`, verify email/mobile to re-issue a QR pass if needed, download a **Participation Certificate (PDF)** after check-in, and submit event **Feedback**.

### Organizer / Admin Experience (Session + CSRF Protected)
- Secure **BCrypt** password login with role-based authorization (`ROLE_ADMIN`, `ROLE_ORGANIZER`).
- Create, edit, open, and close events with capacity enforcement.
- Live **Organizer Dashboard** with KPI cards and 15-second auto-refresh.
- **Camera QR Scanner** (powered by `html5-qrcode`) plus **Manual Check-In** fallback by Registration Code or Mobile Number.
- Duplicate scan rejection and event-mismatch protection.
- **Participant Management** with search, `PRESENT` / `NOT_CHECKED_IN` filters, and participant detail modal.
- **Attendance Reports** with **CSV Export** and **Feedback Summary**.
- Optional **Email Confirmations** with QR PNG attachment (gracefully skipped when SMTP is not configured).

---

## 2. Architecture & Folder Structure

```text
src/main/java/com/eventms/
├── EventManagementApplication.java   # Spring Boot entry point
├── config/                           # SecurityConfig, CsrfCookieFilter, DataInitializer
├── controller/                       # REST Controllers (Auth, PublicCatalog, PublicRegistration, Event, Attendance, Participant, Dashboard, Feedback, Health)
├── dto/
│   ├── request/                      # Validated incoming JSON payloads
│   └── response/                     # Safe API response projections (no passwords/hashes exposed)
├── entity/                           # JPA entities + enums (User, Event, Registration, QrToken, Attendance, Feedback)
├── exception/                        # GlobalExceptionHandler + custom exceptions
├── repository/                       # Spring Data JPA repositories + pessimistic write lock query
└── service/                          # Business logic (EventService, RegistrationService, QrCodeService, AttendanceService, PdfService, EmailService, FeedbackService)

src/main/resources/
├── application.properties            # Environment-driven configuration
└── static/                           # HTML5, CSS3, Vanilla JS + Fetch API frontend
    ├── index.html, events.html, event-details.html, registration.html, registration-success.html, my-ticket.html
    ├── login.html, dashboard.html, manage-events.html, create-event.html, participants.html, qr-scanner.html, attendance-reports.html
    ├── css/style.css
    └── js/ (api.js, auth.js, common.js, public-events.js, registration.js, ticket.js, dashboard.js, manage-events.js, create-event.js, participants.js, scanner.js, reports.js, vendor/html5-qrcode.min.js)
```

---

## 3. Database Schema (ER Diagram)

```mermaid
erDiagram
    USERS ||--o{ EVENTS : creates
    USERS ||--o{ ATTENDANCE : marks
    EVENTS ||--o{ REGISTRATIONS : has
    REGISTRATIONS ||--|| QR_TOKENS : owns
    REGISTRATIONS ||--o| ATTENDANCE : records
    REGISTRATIONS ||--o| FEEDBACK : receives

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password
        varchar role
        boolean enabled
        datetime created_at
    }
    EVENTS {
        bigint id PK
        varchar event_name
        text description
        date event_date
        time start_time
        time end_time
        varchar venue
        int capacity
        varchar registration_status
        bigint created_by FK
        datetime created_at
    }
    REGISTRATIONS {
        bigint id PK
        varchar registration_code UK
        varchar participant_name
        varchar email
        varchar mobile
        varchar organization
        bigint event_id FK
        datetime registration_time
        varchar registration_status
    }
    QR_TOKENS {
        bigint id PK
        bigint registration_id UK,FK
        varchar token_hash UK
        datetime created_at
        boolean active
    }
    ATTENDANCE {
        bigint id PK
        bigint registration_id UK,FK
        bigint checked_in_by FK
        varchar attendance_status
        datetime check_in_time
    }
    FEEDBACK {
        bigint id PK
        bigint registration_id UK,FK
        int rating
        text comments
        datetime submitted_at
    }
```

### Important Constraints & Concurrency Decisions
- **Capacity Safety**: `RegistrationService.registerForEvent` locks the `Event` row via `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`), guaranteeing simultaneous registrations can never exceed `capacity`.
- **Duplicate Registration Prevention**: Enforced both in `RegistrationService` and at the MySQL level via `uk_reg_event_email` and `uk_reg_event_mobile`.
- **QR Security**: Raw 256-bit `SecureRandom` tokens contain zero PII and are never stored in MySQL—only their 64-character **SHA-256 hash** (`token_hash`) is persisted.
- **One Attendance Record**: Enforced by `uk_attendance_registration` on `attendance.registration_id`.
- **IDOR Protection**: Every organizer endpoint checks `ROLE_ADMIN` or event ownership (`event.createdBy == currentUser`) via `EventService.verifyManagementPermission`.

---

## 4. Setup & Running Locally

### Prerequisites
- **Java 21** (or Java 17+)
- **Maven 3.9+**
- **MySQL 8.0+** running on `localhost:3306`

### Step 1: Configure Environment Variables
Copy `.env.example` values and set them in your terminal before starting Spring Boot (never commit `.env` or secrets to GitHub):

**PowerShell (Windows):**
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:APP_ADMIN_EMAIL="admin@eventms.local"
$env:APP_ADMIN_PASSWORD="StrongAdminPassword@123"
```

*(Optional SMTP Email Settings)*:
```powershell
$env:MAIL_HOST="smtp.gmail.com"
$env:MAIL_PORT="587"
$env:MAIL_USERNAME="your_email@gmail.com"
$env:MAIL_PASSWORD="your_app_password"
```

### Step 2: Run the Application
```powershell
mvn spring-boot:run
```
- `createDatabaseIfNotExist=true` creates `event_management_db` automatically on first launch.
- `DataInitializer` seeds the initial `ROLE_ADMIN` account on first run if no admin exists yet. If `APP_ADMIN_PASSWORD` is omitted, a secure random one-time password is printed in the startup console logs.

### Step 3: Access the Application
- **Public Home**: `http://localhost:8080/`
- **Organizer Login**: `http://localhost:8080/login.html`

---

## 5. Running Automated Tests

All integration, security, IDOR, PDF/CSV export, and concurrent capacity tests run against an in-memory H2 database (`test` profile) without modifying your MySQL data:

```powershell
mvn test
```

---

## 6. REST API Summary

| Access | Method | Endpoint | Purpose |
| :--- | :--- | :--- | :--- |
| Public | `GET` | `/api/public/health` | Backend + MySQL health check |
| Public | `GET` | `/api/public/events` | List public events & available seats |
| Public | `GET` | `/api/public/events/{id}` | View single event summary |
| Public | `POST` | `/api/public/events/{id}/registrations` | Register participant & issue QR pass |
| Public | `GET` | `/api/public/registrations/{code}/ticket` | View masked ticket & attendance status |
| Public | `POST` | `/api/public/registrations/{code}/reissue-qr` | Verify email/mobile & issue new QR token |
| Public | `POST` | `/api/public/registrations/{code}/pass-pdf` | Download QR entry pass as PDF |
| Public | `GET` | `/api/public/registrations/{code}/certificate` | Download PDF certificate (if `PRESENT`) |
| Public | `POST` | `/api/public/feedback` | Submit rating & feedback (once per reg) |
| Auth | `GET` | `/api/auth/csrf` | Issue `XSRF-TOKEN` cookie |
| Auth | `POST` | `/api/auth/register` | Register a new `ROLE_ORGANIZER` with college/management details |
| Auth | `POST` | `/api/auth/login` | Organizer/Admin session login |
| Auth | `POST` | `/api/auth/logout` | Invalidate session |
| Auth | `GET` | `/api/auth/me` | Current authenticated organizer |
| Organizer | `POST` | `/api/events` | Create event |
| Organizer | `GET` | `/api/events` | List organizer events |
| Organizer | `GET` | `/api/events/{id}` | Get event details |
| Organizer | `PUT` | `/api/events/{id}` | Update event details/capacity |
| Organizer | `PATCH` | `/api/events/{id}/status` | Open or close registration |
| Organizer | `GET` | `/api/events/{id}/registrations` | Search & filter participants |
| Organizer | `GET` | `/api/registrations/{id}` | View participant details |
| Organizer | `POST` | `/api/attendance/scan` | Verify QR token & mark `PRESENT` |
| Organizer | `POST` | `/api/attendance/manual` | Manual check-in by code or mobile |
| Organizer | `GET` | `/api/events/{id}/attendance` | View check-in log |
| Organizer | `GET` | `/api/events/{id}/attendance/summary` | Event attendance statistics |
| Organizer | `GET` | `/api/events/{id}/attendance/export` | Download CSV attendance report |
| Organizer | `GET` | `/api/events/{id}/feedback` | View event feedback summary |
| Organizer | `GET` | `/api/dashboard/summary` | Aggregated dashboard statistics |
| Admin | `GET` | `/api/admin/organizers` | List/search all organizers (`ROLE_ADMIN` only) |
| Admin | `POST` | `/api/admin/organizers` | Create a new organizer account (`ROLE_ADMIN` only) |
| Admin | `PUT` | `/api/admin/organizers/{id}` | Update organizer details or reset password (`ROLE_ADMIN` only) |
| Admin | `PATCH` | `/api/admin/organizers/{id}/status` | Enable or disable organizer login (`ROLE_ADMIN` only) |
| Admin | `DELETE` | `/api/admin/organizers/{id}` | Delete organizer without linked events/check-ins (`ROLE_ADMIN` only) |

---

## 7. Production Deployment (Render, Railway, Docker)

A multi-stage `Dockerfile` (Java 21 + Maven) is included so you can deploy directly to Render, Railway, Koyeb, Fly.io, or any Docker host.

1. Provision a cloud **MySQL 8** database.
2. Push your code to GitHub (never commit `.env` or hardcoded passwords).
3. Configure these **Environment Variables** in your hosting dashboard:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
   - `APP_ADMIN_NAME`, `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`
   - `APP_BASE_URL` (your `https://...` deployed URL)
   - *(Optional)* `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`
4. Deploy using the `Dockerfile` (or `mvn clean package -DskipTests` and `java -jar target/event-management-system-0.0.1-SNAPSHOT.jar`).
5. Verify `https://<your-domain>/api/public/health` returns `"status": "UP"` and `"databaseStatus": "CONNECTED"`.

