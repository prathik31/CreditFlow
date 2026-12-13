# Credit Flow Backend

Credit Flow is a Java/Spring Boot microservice-style backend for customer, product, invoice, payment, and reminder management. The project contains five independent Spring Boot applications that share a MySQL database and authenticate with JWT tokens issued by the Auth Service.

## Services

| Service | Directory | Port | Database DDL mode |
|---|---|---:|---|
| Auth Service | `creditFlow-Backend/Auth-Service` | 8081 | `validate` |
| Customer Service | `creditFlow-Backend/Customer-Service` | 8082 | `validate` |
| Invoice Service | `creditFlow-Backend/Invoice-service` | 8083 | `validate` |
| Payment Service | `creditFlow-Backend/payment-service` | 8084 | `update` |
| Reminder Service | `creditFlow-Backend/remainder-service` | 8085 | `validate` |

All services use Java 21, Spring Boot 4.1.1, Spring Data JPA, Spring Security, MySQL, Lombok, and Bean Validation. Each Maven module can be run independently.

## Shared configuration

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/creditflow_db
spring.datasource.username=root
spring.datasource.password=1234
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.open-in-view=false
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

jwt.secret="CeVpYQCou6EJVejXneBlVIh7O6gjfDWoR3R/rTkSMd8="
jwt.expiration=3600000
```

Before production use, move database credentials and `jwt.secret` to environment variables or a secrets manager. The checked-in JWT secret is not suitable for a public or production deployment.

## Authentication

The Auth Service issues a signed JWT. The token contains:

- `sub`: username
- `role`: user role
- `userId`: numeric application user ID
- `iat`: issued-at time
- `exp`: expiration time

Send the token in all protected requests:

```http
Authorization: Bearer <jwt-token>
Content-Type: application/json
```

JWTs expire after 3,600,000 milliseconds (one hour). The registered user role is `ADMIN`.

Error response format:

```json
{
  "error": "Error description"
}
```

Common status codes:

| Status | Meaning |
|---|---|
| `200` | Request succeeded |
| `201` | Resource created |
| `204` | Request succeeded without a response body |
| `400` | Validation or malformed request |
| `401` | Missing, invalid, or expired JWT |
| `403` | Valid JWT lacks required role/permission |
| `404` | Resource not found |
| `409` | Conflict or business-rule violation |
| `500` | Unexpected server/database error |

---

# Auth Service

**Base URL:** `http://localhost:8081`

The Auth Service stores application users, hashes passwords with BCrypt, and generates JWTs.

## POST `/api/auth/register`

Public endpoint. Creates an active `ADMIN` user.

### Request

```json
{
  "username": "admin",
  "passwordHash": "StrongPassword123",
  "fullName": "Admin User",
  "email": "admin@example.com"
}
```

| Field | Type | Required | Details |
|---|---|---|---|
| `username` | string | Yes | Must be unique |
| `passwordHash` | string | Yes | Sent as plain text and stored only as a BCrypt hash |
| `fullName` | string | Yes | Display name |
| `email` | string | Yes | Stored as supplied |

### Response `200 OK`

```json
{
  "id": 1,
  "username": "admin",
  "fullName": "Admin User",
  "email": "admin@example.com",
  "role": "ADMIN",
  "active": true,
  "message": "User Register Sucessfully!!"
}
```

The endpoint does not contain explicit validation annotations. Duplicate usernames return `RuntimeException("User Alredy Exists")` and may produce a server error response unless handled externally.

## POST `/api/auth/login`

Public endpoint. Finds the user, verifies the account is active and the password matches, and returns a JWT.

### Request

```json
{
  "username": "admin",
  "passwordHash": "StrongPassword123"
}
```

### Response `200 OK`

The response body is a raw JWT string, not a JSON object:

```text
eyJhbGciOiJIUzI1NiJ9....
```

`Invalid User`, `Account is inactive`, and `Invalid Password` are runtime exceptions and are not converted into a standardized auth error payload by this service.

---

# Customer Service

**Base URL:** `http://localhost:8082`

Manages customer master data. The controller base path is `/api/customer`. Every endpoint requires an authenticated JWT because the security chain has `.anyRequest().authenticated()`.

## Customer object

```json
{
  "id": 1,
  "customerCode": "CUS-0001",
  "customerName": "Acme Traders",
  "email": "billing@acme.example",
  "phone": "+919876543210",
  "address": "12 Market Road",
  "createdAt": "2026-12-10T18:30:00",
  "updatedAt": "2026-12-10T18:30:00"
}
```

| Field | Type | Details |
|---|---|---|
| `id` | number | Generated customer ID |
| `customerCode` | string | Generated as `CUS-` followed by a four-digit ID |
| `customerName` | string | Customer display name |
| `email` | string/null | Duplicate email is rejected during registration |
| `phone` | string/null | Duplicate phone is rejected during registration |
| `address` | string/null | Postal/address text |
| `createdAt` | ISO-8601 local date-time | Creation timestamp |
| `updatedAt` | ISO-8601 local date-time | Last update timestamp |

## POST `/api/customer/register`

Creates a customer. Email and phone uniqueness are checked only when nonblank.

### Request

```json
{
  "customerName": "Acme Traders",
  "email": "billing@acme.example",
  "phone": "+919876543210",
  "address": "12 Market Road"
}
```

### Response `200 OK`

Returns the [Customer object](#customer-object).

## GET `/api/customer/get-by-id/{id}`

Returns one customer.

| Parameter | Location | Type | Details |
|---|---|---|---|
| `id` | path | number | Customer ID |

Returns `CustomerResponse`, or a runtime “Customer not found” error.

## GET `/api/customer/get-all`

Returns an array of all customers.

```json
[
  {
    "id": 1,
    "customerCode": "CUS-0001",
    "customerName": "Acme Traders",
    "email": "billing@acme.example",
    "phone": "+919876543210",
    "address": "12 Market Road",
    "createdAt": "2026-12-10T18:30:00",
    "updatedAt": "2026-12-10T18:30:00"
  }
]
```

## PUT `/api/customer/update/{id}`

Updates the name, address, email, and phone. The customer code and timestamps are not changed by this implementation.

### Request

```json
{
  "customerName": "Acme Trading Ltd",
  "email": "accounts@acme.example",
  "phone": "+919876543211",
  "address": "New Address"
}
```

### Response `200 OK`

Returns the updated [Customer object](#customer-object).

## GET `/api/customer/search/{name}`

Case-insensitive partial-name search.

| Parameter | Location | Type | Details |
|---|---|---|---|
| `name` | path | string | Text contained in `customerName` |

Returns an array of matching [Customer objects](#customer-object).

The controller and security configuration use `/api/customer` versus `/api/customers`; the final security rule authenticates all requests, so the mismatch does not make the endpoint public.

---

# Invoice Service

**Base URL:** `http://localhost:8083`

The Invoice Service manages products and invoices and maintains stock. Read operations require an authenticated JWT. Invoice mutation and all product operations require role `ADMIN`.

## Product object

```json
{
  "productCode": "PRD-0001",
  "productName": "LED Monitor",
  "quantity": 25.000,
  "unitPrice": 12999.99,
  "isActive": true,
  "createdAt": "2026-12-10T18:30:00",
  "updatedAt": "2026-12-10T18:30:00"
}
```

## POST `/api/products`

Creates a product. `ADMIN` required.

### Request

```json
{
  "productName": "LED Monitor",
  "quantity": 25,
  "unitPrice": 12999.99
}
```

| Field | Type | Validation |
|---|---|---|
| `productName` | string | Required, maximum 200 characters |
| `quantity` | decimal | Required, minimum `0`, maximum 9 integer and 3 fraction digits |
| `unitPrice` | decimal | Required, greater than `0.01`, maximum 10 integer and 2 fraction digits |

### Response `201 Created`

Returns a Product object. Product codes are generated as `PRD-0001`, `PRD-0002`, and so on.

## GET `/api/products`

Returns active products only.

## GET `/api/products/code/{productCode}`

Returns one product, including inactive products if found.

## PATCH `/api/products/{productCode}/quantity`

Adds quantity to an active product. `ADMIN` required.

### Request

```json
{
  "quantity": 10.000
}
```

The quantity must be greater than zero and is limited to 9 integer digits and 3 fraction digits.

## PUT `/api/products/{productCode}/price`

Updates an active product price. `ADMIN` required.

### Request

```json
{
  "unitPrice": 13999.99
}
```

The price must be greater than zero and is limited to 10 integer digits and 2 fraction digits.

## DELETE `/api/products/{productCode}`

Soft-deletes a product by setting `isActive` to `false`. `ADMIN` required. Response: `204 No Content`.

## Invoice object

```json
{
  "invoiceNumber": "INV-20261210-0001",
  "customerId": 1,
  "customerName": "Acme Traders",
  "invoiceDate": "2026-12-10T18:30:00",
  "dueDate": "2026-12-11T18:30:00",
  "totalAmount": 25999.98,
  "status": "UNPAID",
  "createdBy": 1,
  "createdAt": "2026-12-10T18:30:00",
  "updatedAt": "2026-12-10T18:30:00",
  "items": [
    {
      "productName": "LED Monitor",
      "quantity": 2.000,
      "unitPrice": 12999.99,
      "lineTotal": 25999.98
    }
  ]
}
```

Invoice statuses are `UNPAID`, `PARTIALLY_PAID`, and `PAID`.

## POST `/api/invoices/create/{customerId}`

Creates an invoice and deducts stock. `ADMIN` required.

### Request

```json
{
  "items": [
    {
      "productCode": "PRD-0001",
      "quantity": 2.000
    }
  ]
}
```

| Field | Type | Validation |
|---|---|---|
| `customerId` | path number | Required positive ID |
| `items` | array | Nonempty |
| `items[].productCode` | string | Required, maximum 30 characters |
| `items[].quantity` | decimal | Required, greater than zero, maximum 9 integer and 3 fraction digits |

### Response `201 Created`

Returns the [Invoice object](#invoice-object).

Each invoice gets a generated number in `INV-yyyyMMdd-NNNN` format. The due date is 24 hours after the invoice date. Line totals use two decimal places and stock is reduced inside the invoice transaction.

## GET `/api/invoices/{id}`

Returns one invoice by numeric ID.

## GET `/api/invoices`

Returns every invoice.

## GET `/api/invoices/customer/{customerId}`

Returns invoices belonging to a customer ID.

## GET `/api/invoices/search/{customerName}`

Case-insensitive partial customer-name search.

## GET `/api/invoices/number/{invoiceNumber}`

Returns an invoice by its generated invoice number.

## PUT `/api/invoices/{id}`

Replaces invoice items and customer assignment, restores the old stock, then deducts the replacement stock. `ADMIN` required. Paid invoices cannot be updated.

### Request

```json
{
  "customerId": 1,
  "items": [
    {
      "productCode": "PRD-0001",
      "quantity": 3.000
    }
  ]
}
```

The request uses the same validation rules as invoice creation; `customerId` must be positive and `items` must be nonempty.

### Response `200 OK`

Returns the updated [Invoice object](#invoice-object).

## DELETE `/api/invoices/{id}`

Deletes the invoice and restores item quantities to stock. `ADMIN` required. Paid invoices cannot be deleted.

Response: `204 No Content`.

## GET `/api/invoices/overdue`

Returns invoices whose due date has passed and whose status is not `PAID`.

### Invoice validation and errors

The invoice exception handler returns:

```json
{
  "error": "Description"
}
```

Typical errors include customer not found, product not found, inactive product, insufficient stock, paid invoice update/delete, duplicate data, invalid body, and invalid first validation field.

---

# Payment Service

**Base URL:** `http://localhost:8084`

Records customer payments and allocates amounts across open invoices. All `/api/payments/**` endpoints require an authenticated JWT with role `ADMIN`.

## POST `/api/payments`

Records a payment and either:

- allocates automatically by invoice order, or
- uses the caller-provided manual allocations.

### Request

```json
{
  "customerId": 1,
  "amount": 10000.00,
  "paymentMethod": "UPI",
  "notes": "July settlement",
  "paymentDate": "2026-12-10T18:30:00",
  "allocations": [
    {
      "invoiceId": 1,
      "allocatedAmount": 10000.00
    }
  ]
}
```

| Field | Type | Required | Validation/details |
|---|---|---|---|
| `customerId` | number | Yes | Positive |
| `amount` | decimal | Yes | Greater than `0.01`, 10 integer and 2 fraction digits |
| `paymentMethod` | enum string | Yes | `CASH`, `UPI`, `BANK_TRANSFER`, `CHEQUE`, `OTHER` |
| `notes` | string | No | Maximum 1000 characters |
| `paymentDate` | ISO-8601 local date-time | No | Defaults to server time |
| `allocations` | array | No | Manual invoice allocations |
| `allocations[].invoiceId` | number | If allocations are supplied | Positive |
| `allocations[].allocatedAmount` | decimal | If allocations are supplied | Greater than `0.01`, 10 integer/2 fraction digits |

If `allocations` is omitted or empty, allocation uses open invoices for the customer in repository order and stops when the payment is fully allocated.

Manual allocation rules:

- allocations must belong to the payment customer;
- an invoice may appear only once;
- the invoice must have an outstanding balance;
- no allocation may exceed its invoice balance;
- allocation totals must exactly equal the payment amount;
- the payment amount must not exceed the customer's total outstanding balance.

### Response `201 Created`

```json
{
  "id": 1,
  "paymentReference": "PAY-7d37d1ed-b2df-4a3d-a0e8-123456789abc",
  "customerId": 1,
  "paymentDate": "2026-12-10T18:30:00",
  "amount": 10000.00,
  "paymentMethod": "UPI",
  "notes": "July settlement",
  "recordedBy": 1,
  "createdAt": "2026-12-10T18:30:00",
  "allocations": [
    {
      "invoiceId": 1,
      "allocatedAmount": 10000.00,
      "totalPaid": 10000.00,
      "balanceAmount": 15999.98
    }
  ]
}
```

Allocation fields describe the state after the allocation:

- `allocatedAmount`: amount allocated to this invoice by this payment
- `totalPaid`: total allocations for this invoice
- `balanceAmount`: invoice total minus all allocations

The invoice status changes to `PAID` when its outstanding amount reaches zero and `PARTIALLY_PAID` otherwise.

## GET `/api/payments`

Returns all payments, newest payment date first.

## GET `/api/payments/{id}`

Returns one payment.

| Parameter | Location | Validation |
|---|---|---|
| `id` | path | Positive long |

## GET `/api/payments/customer/{customerId}`

Returns a customer's payments, newest first.

## GET `/api/payments/reference/{reference}`

Returns a payment by exact `paymentReference`, for example `PAY-<UUID>`.

## GET `/api/payments/invoice/{invoiceId}`

Returns payments that allocated funds to the invoice.

## Payment error format

```json
{
  "error": "Payment exceeds the customer's total outstanding balance"
}
```

The payment service also handles:

- `400` for first Bean Validation error, malformed enum/value, invalid unreadable body, or nonpositive path IDs;
- `404` for missing customer or invoice;
- `409` for allocation conflicts and unsupported payment/business-state operations;
- `401` for missing/invalid claims;
- `403` for a valid non-`ADMIN` JWT.

---

# Reminder Service

**Base URL:** `http://localhost:8085`

Reminder endpoints require an authenticated JWT with the `ADMIN` role. Requests from the Vite frontend at `http://localhost:5173` are allowed by the Reminder Service CORS configuration. CORS allows `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, and `OPTIONS`, and the `Authorization`, `Content-Type`, and `Accept` headers. The service uses a bearer JWT and does not require credentialed browser requests.

## Reminder endpoints

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/reminders` | List all reminder records |
| `GET` | `/api/reminders/{id}` | Get a reminder by ID |
| `GET` | `/api/reminders/invoice/{invoiceId}` | List reminders for an invoice |
| `GET` | `/api/reminders/customer/{customerId}` | List reminders for a customer |
| `GET` | `/api/reminders/pending` | List pending reminders |
| `GET` | `/api/reminders/failed` | List failed reminders |
| `GET` | `/api/reminders/overdue-invoices` | List overdue invoices |
| `POST` | `/api/reminders/process` | Trigger a reminder processing cycle |

Send `Authorization: Bearer <jwt-token>` with each request. Browser preflight `OPTIONS` requests are handled without JWT authentication; this does not make the reminder endpoints public.

---

# Running the project

Prerequisite:

- JDK 21
- MySQL on `localhost:3306`
- database `creditflow_db`
- matching tables for the services' JPA entities

Start each service from its module directory:

```powershell
cd "C:\Users\prath\OneDrive\Desktop\Credit Flow\creditFlow-Backend\Auth-Service"
.\mvnw.cmd spring-boot:run

cd "..\Customer-Service"
.\mvnw.cmd spring-boot:run

cd "..\Invoice-service"
.\mvnw.cmd spring-boot:run

cd "..\payment-service"
.\mvnw.cmd spring-boot:run

cd "..\remainder-service"
.\mvnw.cmd spring-boot:run
```

For the frontend, open a separate terminal in `creditFlow-Frontend/creditflow-frontend` and run:

```powershell
npm install
npm run dev
```

The Vite development server uses `http://localhost:5173`, which is the origin permitted by the Reminder Service CORS configuration. Restart the Reminder Service after changing its security or CORS configuration.

Or build and test a module:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
java -jar target\<module-name>-0.0.1-SNAPSHOT.jar
```

Recommended startup order:

1. MySQL
2. Auth Service
3. Register/login to obtain a JWT
4. Customer, Invoice, Payment, and Reminder services
5. React/Vite frontend

Example login flow:

```powershell
$login = @{
  username = "admin"
  passwordHash = "StrongPassword123"
} | ConvertTo-Json

$token = Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8081/api/auth/login" `
  -ContentType "application/json" `
  -Body $login

$headers = @{ Authorization = "Bearer $token" }

Invoke-RestMethod `
  -Method Get `
  -Uri "http://localhost:8082/api/customer/get-all" `
  -Headers $headers
```

## Request conventions

- JSON request and response bodies use camelCase field names.
- Decimal values are JSON numbers or numeric strings accepted by Jackson/Bean Validation.
- Date and time fields use ISO-8601 local date-time strings without a timezone, for example `2026-12-10T18:30:00`.
- IDs are database-generated `Long` values.
- The backend is stateless; no HTTP session is created.
