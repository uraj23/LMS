# Leave Management Server

Simple REST API built with Java 24, Spring Boot, Spring Data JPA, and MySQL.

## Run

1. Create or start a MySQL server.
2. Set the `DB_USERNAME` and `DB_PASSWORD` environment variables for your MySQL account. `DB_USERNAME` defaults to `root`; `DB_PASSWORD` is required.
3. Run:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
mvn spring-boot:run
```

The API will start at `http://localhost:8080`.

## API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/employees` | List employees |
| POST | `/api/employees` | Create employee |
| GET | `/api/employees/{id}` | Get employee |
| DELETE | `/api/employees/{id}` | Delete employee |
| GET | `/api/leaves` | List leave requests |
| GET | `/api/leaves/employee/{employeeId}` | List employee leave requests |
| POST | `/api/leaves` | Submit leave request |
| PUT | `/api/leaves/{id}/approve` | Approve leave request |
| PUT | `/api/leaves/{id}/reject` | Reject leave request |

Example employee:

```json
{
  "name": "Asha Patel",
  "email": "asha@example.com"
}
```

Example leave request:

```json
{
  "employeeId": 1,
  "startDate": "2026-12-01",
  "endDate": "2026-12-03",
  "reason": "Personal leave"
}
```

## MCP tools

The server exposes a Streamable HTTP MCP endpoint at:

```text
http://localhost:8080/mcp
```

Available tools:

- `apply_leave`
- `get_leave_balance`

For `apply_leave`, pass `employeeId`, `startDate`, `endDate`, and `reason`.
For `get_leave_balance`, pass `employeeId`.
