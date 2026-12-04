# Requirements Specification: Job Application Tracker

## Purpose and scope

The Job Application Tracker is a local desktop application for students and new graduates who need to organize job applications, follow their progress, and remember follow-up dates. It consists of a JavaFX desktop client, a Spring Boot REST API, and a PostgreSQL database.

The system covers recording and maintaining applications, tracking their status history, finding applications, viewing follow-up reminders, and producing summary reports and CSV exports. It is intended for one local user and does not provide multi-user accounts.

## Stakeholders

- **Students and new graduates:** primary users who record and manage their job applications.
- **Project developer:** Syed Areeb Akhtar, responsible for designing, building, and testing the CP3490 project.
- **Course instructor and assessors:** review the project deliverables and evaluate whether the system meets its requirements.

## Functional Requirements

Priorities are **P1 (core requirement)** and **P2 (planned for a later sprint)**.

### Application CRUD

| ID | Requirement | Priority |
|---|---|---|
| FR-01 | The system shall allow a user to create an application with a company, role title, initial status of Applied, applied date, notes, and an optional job URL. | P1 |
| FR-02 | The system shall display a list of saved applications and allow the user to retrieve the details of one application by its unique identifier. | P1 |
| FR-03 | The system shall allow a user to update the company, role title, notes, job URL, applied date, and follow-up date of an application. | P1 |
| FR-04 | The system shall allow a user to delete an application, after which that application shall no longer appear in application queries. | P1 |

### Status pipeline

| ID | Requirement | Priority |
|---|---|---|
| FR-05 | The system shall allow status transitions from Applied to Interview or Rejected, and from Interview to Offer or Rejected; it shall reject every other status transition and leave the application unchanged when a transition is rejected. | P1 |
| FR-06 | The system shall record the initial Applied status and each subsequent status change with the previous status (when applicable), new status, and change timestamp in UTC ISO 8601 format, and shall make the ordered history retrievable for that application. | P1 |
| FR-07 | The system shall provide the duration spent in each status as the number of complete 24-hour periods between that status's entry timestamp and its exit timestamp; for the current status, it shall calculate the duration through the time of the request. | P1 |

### Filtering and search

| ID | Requirement | Priority |
|---|---|---|
| FR-08 | The system shall return only applications whose current status exactly matches the requested status when a status filter is supplied. | P1 |
| FR-09 | The system shall search company names using a case-insensitive substring match and return every application whose company contains the search text. | P1 |
| FR-10 | The system shall filter applications by applied date using an inclusive start date, an inclusive end date, or both; it shall reject a request with neither date or with a start date later than the end date. | P1 |

### Follow-up reminders

| ID | Requirement | Priority |
|---|---|---|
| FR-11 | The system shall allow a user to set or change an optional follow-up date on an application. | P1 |
| FR-12 | The system shall list applications with follow-up dates on or after the current local date as upcoming, and applications with follow-up dates before the current local date as overdue; applications without a follow-up date shall appear in neither list. | P1 |

### Reporting

| ID | Requirement | Priority |
|---|---|---|
| FR-13 | The system shall report the number of applications grouped by ISO calendar week of applied date and the interview conversion rate, calculated as the percentage of all applications that have reached Interview at least once; when there are no applications, it shall report a conversion rate of 0%. | P2 |
| FR-14 | The system shall export all saved applications as a UTF-8 CSV file with a header row and one row per application, including company, role title, current status, applied date, notes, job URL, and follow-up date. | P2 |

### Desktop client

| ID | Requirement | Priority |
|---|---|---|
| FR-15 | The system shall provide a JavaFX desktop client that uses the Spring Boot REST API for application data and operations and does not connect directly to PostgreSQL. | P1 |

## Requirement status

FR-13 and FR-14 are planned for a later sprint. All other functional requirements are in the initial planned scope.

## Non-Functional Requirements

### Usability

| ID | Requirement |
|---|---|
| NFR-01 | The system shall allow at least two of three first-time student or new-graduate testers to create an application and retrieve it from the list within two minutes after a five-minute orientation. |

### Reliability

| ID | Requirement |
|---|---|
| NFR-02 | The system shall preserve all 20 successfully saved test applications, with their field values unchanged, after the Spring Boot API is restarted while PostgreSQL remains available. |

### Performance

| ID | Requirement |
|---|---|
| NFR-03 | With 1,000 applications in the local PostgreSQL database, the application list request shall complete in under 500 ms at the 95th percentile across 20 consecutive requests on the developer's machine. |

### Maintainability

| ID | Requirement |
|---|---|
| NFR-04 | The project shall maintain automated test coverage of at least 70% of Spring service-layer code lines, measured by the project's Maven coverage report. |

### Security

| ID | Requirement |
|---|---|
| NFR-05 | The system shall return a 4xx HTTP response, never a 5xx response, for requests containing missing required fields, invalid field values, or malformed request data, and shall not persist the invalid request. |
| NFR-06 | The repository shall contain no production credentials; any credentials supplied as local development defaults shall be clearly identified as development-only and replaceable through local configuration or environment variables. |
| NFR-07 | The system shall allow its single local user to use the application without setting up or signing in to an account. |

### Accessibility

| ID | Requirement |
|---|---|
| NFR-08 | The user shall be able to navigate the desktop client and complete its available application workflows using only the keyboard, without a mouse. |
| NFR-09 | The desktop client shall display default body text at a minimum size of 12 points at 100% display scaling. |

### Portability

| ID | Requirement |
|---|---|
| NFR-10 | With Java 17 or later and Docker available, the application shall launch and support create, list, update, and delete application workflows on Windows, macOS, and Linux. |

## Out of scope

- User accounts, authentication, and multi-user access.
- Hosting the application as a public or multi-tenant web service.
- Automatically finding jobs, submitting applications, or contacting employers.
- Storing or editing resume files; users may record a resume version in application notes.
- Integrations with third-party job boards, email, or calendar services.
