# Railway Ticketing System

A Java desktop application developed as part of the Software Testing course at the Technical University of Sofia.

The project demonstrates railway ticket booking functionality and the practical application of software testing techniques.

## Features

- Train search by destination and departure time
- One-way and round-trip ticket pricing
- Dynamic pricing and railcard discounts
- Passenger categories and concessions
- Reservation creation, viewing, modification and cancellation
- Customer profile management
- Promotional discount coupons
- Graphical user interface using Java Swing

## Technologies

- Java 17+
- Java Swing
- Maven
- JUnit 5
- Git and GitHub

## Software Testing

The project covers the following testing techniques:

- Requirements analysis and Gherkin scenarios
- Static testing and code review
- Statement, Decision and Condition Coverage
- Control-flow graph analysis
- Automated unit and component integration testing
- Equivalence Class Partitioning (ECP)
- Boundary Value Analysis (BVA)
- Decision Table Testing
- State Transition Testing
- Requirements Traceability Matrix (RTM)
- Regression testing

### Test Results

The final recorded test execution produced 127 passed tests.

| Service | Line Coverage | Branch Coverage |
|---|---:|---:|
| RailwayService | 100% | 100% |
| CustomerService | 100% | 100% |
| PromotionService | 100% | 100% |
| ReservationService | 100% | 97% |

All four service classes achieved 100% method coverage.

## Running the Project

### Prerequisites

- JDK 17 or later
- Apache Maven

### Build and test

```bash
mvn clean test
```

### Launch the application

Open the project in your preferred Java IDE and run
`RailwayApp.java` under `src/main/java/com/railway`.

## Project Structure

- `src/main/java/com/railway` — application source code
- `src/test/java/com/railway` — automated JUnit tests
- `pom.xml` — Maven configuration

## Limitations

This application is an educational prototype using predefined
train schedules and in-memory storage. Real payment processing,
authentication and external railway integrations are outside
the current implementation scope.
