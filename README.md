# Doctor Appointment System (Spring Boot)

This project implements the interview problem with:
- doctor/patient registration
- doctor availability declaration (1-hour slots, 9am-9pm day window)
- slot discovery across doctors sorted by slot time
- appointment booking/cancellation
- search appointments by doctor name or patient name
- waitlist with FIFO promotion on cancellation

## Tech Stack
- Java 17
- Spring Boot 3
- Spring Data JPA
- H2 (in-memory) for interview speed

## Why This Design
- Layered design: `api -> service -> repository -> domain`
- Business rules are centralized in `AppointmentService`
- Concurrency safety:
  - patient row is locked while booking
  - doctor slot row is locked while booking/cancel
  - prevents double booking and inconsistent slot assignment under simultaneous requests

## API Quick View
- `POST /api/doctors/register`
- `POST /api/doctors/{doctorId}/availability`
- `POST /api/patients/register`
- `GET /api/slots/available?date=YYYY-MM-DD`
- `POST /api/appointments/book`
- `POST /api/appointments/{bookingId}/cancel`
- `GET /api/appointments/search?doctorName=&patientName=`
- `GET /api/appointments/doctor/{doctorId}?date=YYYY-MM-DD`
- `GET /api/appointments/patient/{patientId}?date=YYYY-MM-DD`

## Run
```bash
mvn spring-boot:run
```

## Test
```bash
mvn test
```

## Coverage + Quality Gate
```bash
mvn clean verify
```

This generates JaCoCo coverage under `target/site/jacoco` and fails the build if coverage drops below configured thresholds.

## CI Pipeline
GitHub Actions workflow: `.github/workflows/ci.yml`
- runs on push/PR
- executes `mvn clean verify`
- uploads test and JaCoCo artifacts

## Interview Version vs Production Version
- Interview mode: H2 in-memory, single service instance, direct DB locking.
- Production mode recommendation:
  - PostgreSQL with the same transactional model
  - unique constraints + indexes on `(doctor_id, start_time)` and `(patient_id, slot_start_time, status)`
  - optional Redis queue for very high-contention waitlist orchestration
