# Patient Appointment Scheduling REST API

![Build](https://github.com/Mahalaxmi2003/patient-appointment-api/actions/workflows/ci.yml/badge.svg)

A REST API for a clinic to register patients and doctors, and to **book, reschedule and cancel appointments**, built with **Java 17, Spring Boot 3, Spring Data JPA and MySQL**. API documentation is generated with **Swagger / OpenAPI**.

## Booking Rules
1. Appointments must be in the **future**.
2. Slots are **30 minutes** and start on the hour or half hour (10:00, 10:30 …).
3. Clinic hours are **09:00–17:00** (last slot 16:30).
4. A doctor **cannot be double-booked** for the same slot → `409 Conflict`.
5. A patient cannot have **two appointments at the same time** → `409 Conflict`.
6. Only `BOOKED` appointments can be rescheduled or cancelled. A cancelled slot becomes free again.

## Tech Stack
Java 17 · Spring Boot 3 · Spring Data JPA · Hibernate · MySQL · Swagger (springdoc-openapi) · JUnit 5 · Mockito · H2 (tests) · Maven · GitHub Actions

## API Endpoints
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/patients` | Register a patient |
| GET | `/api/patients` · `/api/patients/{id}` | List / get patients |
| GET | `/api/patients/{id}/appointments` | A patient's appointments |
| POST | `/api/doctors` | Add a doctor |
| GET | `/api/doctors?specialization=Cardiology` | List doctors (optional filter) |
| GET | `/api/doctors/{id}/schedule?date=2026-06-02` | A doctor's appointments for a day |
| POST | `/api/appointments` | Book an appointment |
| GET | `/api/appointments/{id}` | Get an appointment |
| PUT | `/api/appointments/{id}/reschedule` | Move to a new time |
| PUT | `/api/appointments/{id}/cancel` | Cancel |

Full interactive docs: **http://localhost:8080/swagger-ui.html**

### Example: book an appointment
```http
POST /api/appointments
Content-Type: application/json

{ "patientId": 1, "doctorId": 1, "appointmentTime": "2026-06-02T10:30:00", "reason": "Follow-up" }
```

### Example: slot already taken (409)
```json
{
  "status": 409,
  "error": "Conflict",
  "message": "The doctor is already booked at 2026-06-02T10:30"
}
```

## Project Structure
```
src/main/java/com/mahalaxmi/appointment/
├── controller/   # PatientController, DoctorController, AppointmentController
├── service/      # AppointmentService (booking rules), PatientService, DoctorService
├── repository/   # Spring Data JPA repositories
├── model/        # Patient, Doctor, Appointment entities + AppointmentStatus enum
├── dto/          # AppointmentRequest, RescheduleRequest
└── exception/    # custom exceptions + GlobalExceptionHandler
```

## How to Run
**Requirements:** Java 17+, Maven, MySQL 8
```bash
export DB_USERNAME=root
export DB_PASSWORD=yourpassword
mvn spring-boot:run
```
Then open http://localhost:8080/swagger-ui.html to try every endpoint in the browser, or use **Postman**.

## Tests
```bash
mvn test
```
- **Unit tests** (JUnit 5 + Mockito) for every booking rule, using a fixed `Clock` so results never depend on today's date
- **Controller tests** (MockMvc) for 201 / 400 / 404 / 409 responses
- **Integration test** running the full flow (book → double-book rejected → cancel → rebook) on an in-memory H2 database
- **GitHub Actions** runs the build and all tests on every push
