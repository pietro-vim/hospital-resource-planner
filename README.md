# Hospital Resource Planner (HRP)

Hospital Resource Planner (HRP) is a desktop application designed to simplify workforce management in hospitals and healthcare facilities.

The system centralizes staff management, shift scheduling, certifications, leave requests, and reporting in a single application, helping HR departments and ward managers organize daily operations while ensuring compliance with contractual rules and minimum staffing requirements.

Developed in Java with JavaFX, HRP provides an intuitive interface for managing healthcare personnel through role-based access.

---

## Features

- Staff management (doctors, nurses, healthcare workers)
- Department, role, and employment contract management
- Manual and automatic shift scheduling
- Automatic validation of scheduling rules
- Leave and permission request workflow
- Shift swap requests between employees
- Certification and contract expiration monitoring
- In-app notifications for important events
- Reports and working hours statistics
- Department KPI dashboard
- Audit log for system operations
- Database backup and restore
- CSV and PDF export

---

## User Roles

### HR Administrator

- Manage employee records
- Manage contracts and certifications
- Generate reports and statistics
- Monitor upcoming expirations
- Import and export data

### Ward Manager

- Create and manage shift schedules
- Approve leave requests
- Approve shift swaps
- Monitor department staffing coverage

### Healthcare Staff

- View personal schedule
- Submit leave and permission requests
- Request shift swaps
- Receive notifications

---

## Shift Planning

HRP supports both **manual** and **automatic** scheduling.

The automatic planner generates monthly schedules while checking several contractual constraints before assigning each shift, helping reduce planning errors and ensuring adequate department coverage.

The system also prevents assignments when mandatory certifications or qualifications are missing.

---

## Reports

The application provides reports for:

- Regular working hours
- Night shifts
- Overtime
- Department coverage
- Workforce statistics
- Personal shift distribution

Reports can be exported for administrative purposes.

---

## Tech Stack

- Java 17
- JavaFX
- SQLite
- Java RMI
- JUnit

---

## Future Improvements

The project has been designed to support future extensions, including:

- Integration with attendance (badge) systems
- AI-assisted shift optimization
- Mobile application for healthcare staff
- Email notification support

---

## Authors

- Pietro Mezzatesta
- Ossama Boulakhdar
