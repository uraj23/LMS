# HR Client

Standalone Spring Boot application that calls the Leave Management Server's MCP tools over Streamable HTTP.

## Requirements

- Java 24
- Maven 3.9+
- Leave Management Server running with MCP enabled at `http://localhost:8080/mcp`
- A JWT issuer that includes the employee ID claim used by this application

## Run

Set the JWT issuer and OpenAI credentials in PowerShell, then run from the `hrclient` directory:

```powershell
$env:JWT_ISSUER_URI = "https://your-identity-provider/"
$env:OPENAI_API_KEY = "your-api-key"
$env:SPRING_AI_MODEL_CHAT = "openai"
# Optional; defaults to gpt-4o-mini
$env:OPENAI_CHAT_MODEL = "gpt-4o-mini"
mvn spring-boot:run
```

The HR client listens on `http://localhost:8081`. All endpoints require a valid JWT bearer token. By default, the token must contain a numeric `employee_id` claim; set `EMPLOYEE_ID_CLAIM` to use a different claim name. To use another MCP server URL, set `LEAVE_SERVER_MCP_URL` before starting the application.

## HR API

Check an employee's current annual leave balance (requires a bearer token):

```http
GET /api/hr/employees/1/leave-balance
Authorization: Bearer <JWT>
```

Submit a structured leave request:

```http
POST /api/hr/leave-requests
Authorization: Bearer <JWT>
Content-Type: application/json

{
  "employeeId": 1,
  "startDate": "2026-12-01",
  "endDate": "2026-12-03",
  "reason": "Personal leave"
}
```

Both endpoints invoke the corresponding MCP tool on the Leave Management Server. The HR client does not connect directly to the leave database.

## Conversational leave request

Set `SPRING_AI_MODEL_CHAT=openai` and `OPENAI_API_KEY` as shown above, then send a natural-language request:

```http
POST /api/hr/chat
Authorization: Bearer <JWT>
Content-Type: application/json

{
  "message": "I want to take leave for three days starting 2026-12-01"
}
```

The JWT must contain a numeric `employee_id` claim (or the claim named by `EMPLOYEE_ID_CLAIM`). The employee ID is not taken from the chat text.

The chat asks for any missing details, such as the reason, then returns a proposal with a `conversationId`. Send the same `conversationId` with `"message": "yes"` to submit, or `"message": "no"` to cancel. A leave request is not submitted until the user confirms.

Conversation example:

1. Send the initial message. If the reason is missing, the response has status `NEED_DETAILS` and asks for it.
2. Send the answer using the returned `conversationId`. The response has status `AWAITING_CONFIRMATION` and includes the proposed dates and reason.
3. Send `"yes"` with that `conversationId`. The response has status `SUBMITTED` and includes the created leave request. Send `"no"` instead to cancel.

Pending chat proposals are held in memory for 15 minutes. They are lost if the HR client restarts.
