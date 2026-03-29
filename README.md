# Booking System API

Booking system code test for codigo.

## How to Spin Up

Run the application in detached mode with:

```powershell
docker compose up --build -d
```

This starts the Spring Boot application together with PostgreSQL and Redis.

## Database Design

![Detailed class diagram](diagram/detailed_class_diagram.png)

The database design is centered around the booking flow.

- `User` stores account and authentication-related information.
- `Country` scopes available packs and classes by location.
- `Pack` defines a purchasable credit package. (Named packages as table but named pack in the code due to java restrictions)
- `UserPackage` represents a purchased package owned by a user, including remaining credits and validity dates.
- `ClassEntity` stores each bookable fitness or wellness class. (Same as packages, named classes as table but named ClassEntity in the code due to java restrictions))
- `Booking` links a user, a class, and the user package used for the booking.
- `PaymentCard` stores saved cards for a user.
- `Transaction` records important financial and booking-related actions for audit and history purposes. When a user buys a package, or books a booking, cancel booking, waitlist a class or get refunded, the credit movements and the financial movements will be recorded here for reconcilatory purposes.

## Authentication Flow and How to Test

Swagger UI will be available at `http://localhost:8087/swagger-ui/index.html`. after application setup.

To test the authentication flow:

1. Create a new user using the register API.
2. Verify the user using the verify user API by providing the same email that was just registered.
 Verify email API just needs one input (email address and will verify that email). The verify-email endpoint is designed this way for easier testing because email sending is mocked in this project.
3. Log in with that verified account to receive a Bearer token.
4. Use the Bearer token in Swagger to authenticate and test the remaining protected APIs.



## Forgot Password and Reset Password

If a user forgets their password, they can call the forgot password API.

The system will:

- generate a reset token,
- send that reset token to the user's email through the mocked mail flow,
- store the token in Redis with a validity period of 1 hour.

Once the user has the token, they can call the reset password API with the token and a new password.

## Assumptions Made

There are several assumptions made during development:

- If someone else is currently booking the same class, another user cannot book at the same time. There are other ways to handle concurrency, but in this implementation the booking flow is locked while one person is currently booking.
- If a user tries to book a class and the booking is already full, the system returns a booking full error immediately instead of waitlisting automatically.
- It is assumed the client side will show a modal asking the user whether they want to join the waitlist. If the user agrees, the client can call the separate waitlist API.

## Known Gaps

- Unit tests have not been implemented yet.
- Redis is currently used for password reset token storage and distributed locking during concurrent booking scenarios. Broader caching support has not been fully implemented yet, and cache eviction policies still need to be defined and refined more thoroughly.

## Logging

Logging for every API is enabled by default. Logging filter will log headers, params, method, body and also client's ip address and metadata. This behavior can be disabled in the application.yml by setting logfilter config to false.
```
logfilter:
  api:
    enabled: false
```


## Architecture and Tech Stack

The architecture is simple and straightforward.

![Architecture diagram](diagram/architecture.png)

We have the client, we have the Booking API, and the API communicates with the PostgreSQL database and Redis server.

## Tech Stack

- Java 17
- Spring Boot 3.5
- Spring Web, Spring Data JPA, Spring Security, Validation
- PostgreSQL
- Redis and Redisson
- Quartz Scheduler
- Swagger / OpenAPI via springdoc
- Lombok
