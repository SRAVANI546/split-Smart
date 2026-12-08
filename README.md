# split-Smart

SplitSmart — Spring Boot REST API for splitting shared expenses between friends.

## Stack

- Java 17, Spring Boot 3.1 (Web, Data JPA, Security, Bean Validation)
- MySQL 8
- JWT authentication (`Authorization: Bearer <token>`)

## Run

The API needs a MySQL database (defaults: `jdbc:mysql://localhost:3306/splitsmart`, user `root` / `root`).
Schema tables are created automatically on startup (`spring.jpa.hibernate.ddl-auto=update`).

```bash
mvn spring-boot:run     # http://localhost:8080
mvn test                # unit tests
```

Configuration is overridable through environment variables:

| Variable | Default |
| --- | --- |
| `SERVER_PORT` | `8080` |
| `DB_URL` | `jdbc:mysql://localhost:3306/splitsmart?createDatabaseIfNotExist=true&serverTimezone=UTC` |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` |
| `JWT_SECRET` | development placeholder — set a real 32+ character secret in production |
| `JWT_EXPIRATION` | `86400000` (24h, ms) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` |

## API

All endpoints except `POST /api/auth/register` and `POST /api/auth/login` require a JWT.

### Auth

| Method | Path | Description |
| --- | --- | --- |
| POST | `/api/auth/register` | Create an account, returns token + user |
| POST | `/api/auth/login` | Log in, returns token + user |

```bash
curl -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alice","email":"alice@example.com","password":"secret123"}'
```

### Users

| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/users/me` | Current user |
| GET | `/api/users` | All users |

### Groups

| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/groups` | Groups the current user belongs to |
| POST | `/api/groups` | Create a group (creator becomes a member) |
| GET | `/api/groups/{groupId}` | Group with members |
| PUT | `/api/groups/{groupId}` | Rename / update description |
| DELETE | `/api/groups/{groupId}` | Delete group with its expenses and settlements |
| POST | `/api/groups/{groupId}/members` | Add a member by email |
| DELETE | `/api/groups/{groupId}/members/{userId}` | Remove a member (owner cannot be removed) |
| GET | `/api/groups/{groupId}/balances` | Net balance per member + suggested settlements |

### Expenses

| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/groups/{groupId}/expenses` | Expenses of a group |
| POST | `/api/groups/{groupId}/expenses` | Add an expense |
| GET | `/api/expenses/{expenseId}` | Single expense |
| PUT | `/api/expenses/{expenseId}` | Update an expense |
| DELETE | `/api/expenses/{expenseId}` | Delete an expense |

```bash
curl -X POST localhost:8080/api/groups/1/expenses \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"description":"Hotel","amount":90,"paidById":1,"participantIds":[1,2,3]}'
```

Participants split the amount evenly. When `participantIds` is omitted the payer is the only participant.

### Settlements

| Method | Path | Description |
| --- | --- | --- |
| GET | `/api/groups/{groupId}/settlements` | Settlements recorded for a group |
| POST | `/api/settlements` | Record a payment between two members |
| GET | `/api/settlements/{settlementId}` | Single settlement |
| DELETE | `/api/settlements/{settlementId}` | Delete a settlement |

```bash
curl -X POST localhost:8080/api/settlements \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"groupId":1,"payerId":2,"recipientId":1,"amount":30}'
```

### Balances

`GET /api/groups/{groupId}/balances` returns, for every member, what they paid, their share and their net
balance (positive = the group owes them), plus a greedily simplified list of transfers that settles the group:

```json
{
  "groupId": 1,
  "groupName": "Goa Trip",
  "balances": [
    {"userId": 1, "name": "Alice", "paid": 90.00, "share": 30.00, "netBalance": 60.00},
    {"userId": 2, "name": "Bob", "paid": 0.00, "share": 30.00, "netBalance": -30.00}
  ],
  "suggestedSettlements": [
    {"fromUserId": 2, "fromName": "Bob", "toUserId": 1, "toName": "Alice", "amount": 30.00}
  ]
}
```

## Errors

Validation and business errors return a JSON body:

```json
{
  "timestamp": "2026-12-08T11:08:59.510Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {"amount": "amount must be greater than zero"}
}
```

`400` validation/business rule, `401` missing or invalid token, `403` not a member of the group,
`404` unknown id, `409` duplicate email or member.
