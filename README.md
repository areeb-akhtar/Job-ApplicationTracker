# Job Application Tracker

## Problem statement

Job seekers often lose track of their applications, follow-up deadlines, and which resume version they sent to each employer. This project will provide one place to organize applications and keep that information easy to review.

## Planned features

1. **Application CRUD** — create, view, update, and delete job applications.
2. **Status pipeline with timestamped history** — track each application through its stages and keep a timestamped history of status changes.
3. **Filtering and search** — find applications by their details and current status.
4. **Follow-up reminders dashboard** — see upcoming follow-up deadlines in one place.
5. **Summary reporting and CSV export** — review application summaries and export application data as CSV.

## Tech stack

- Java 17
- Spring Boot
- PostgreSQL via Docker
- Hibernate/JPA
- Maven
- JavaFX desktop client

## Repository layout

```text
.
├── README.md
├── docker-compose.yml       # Planned at the repository root
├── docs/                    # Project documentation
├── src/
│   ├── backend/             # Spring Boot backend
│   └── client/              # JavaFX desktop client
└── .github/
    └── copilot-instructions.md
```

## Team

**Syed Areeb Akhtar** — sole developer for CP3490.

## Project history

A first prototype existed, and the project was re-delivered incrementally by sprint for this course.

## Documentation

- [Requirements Specification](docs/RequirementsSpecification.md)
- [Risk Register](docs/RiskRegister.md)
- [Product Backlog](docs/ProductBacklog.md)

## Running the project

Prerequisites: Java 17 or later, Maven, and Docker with the Compose plugin.

From the repository root, start PostgreSQL:

```shell
docker compose up -d
```

Then run the Spring Boot backend:

```shell
mvn -f src/backend/pom.xml spring-boot:run
```

## Running the client

With the backend running at `http://localhost:8080`, start the JavaFX desktop client from the repository root:

```shell
mvn -f src/client/pom.xml javafx:run
```