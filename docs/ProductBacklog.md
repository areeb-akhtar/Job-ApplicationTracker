# Product Backlog

This backlog is derived from the [Requirements Specification](RequirementsSpecification.md). Story points are relative estimates.
Status is based on implementation evidence: Done means merged into main, In progress means implementation exists on an unmerged feature branch, and Planned means no implementation was found.

## User stories

| Story ID | Status | Issue | User story | Linked requirement(s) | Priority (Must/Should/Could) | Story points | Planned sprint | Acceptance criteria |
|---|---|---|---|---|---|---:|---|---|
| US-01 | Done | #? | As a job seeker, I can add an application with its company, role title, applied date, notes, and optional job URL so that I can keep its details in one place. | FR-01 | Must | 3 | Sprint 1 | Given company, role title, applied date, and notes with an optional job URL, when I save an application, then it is stored with status Applied and the supplied values appear when I retrieve it. |
| US-02 | Done | #? | As a job seeker, I can view a list of my applications and open one application so that I can review their details. | FR-02 | Must | 2 | Sprint 1 | Given saved applications, when I open the list, then each saved application is shown. When I open an application by its identifier, then its saved details are shown; an unknown identifier returns not found. |
| US-03 | Done | #? | As a job seeker, I can edit an application's details so that I can keep its information accurate. | FR-03 | Must | 3 | Sprint 1 | Given an existing application, when I update its company, role title, notes, job URL, applied date, or follow-up date, then the changed values are saved and returned on the next read. |
| US-04 | Done | #? | As a job seeker, I can delete an application so that I can remove records I no longer need. | FR-04 | Must | 1 | Sprint 1 | Given an existing application, when I delete it, then it no longer appears in the list and retrieving it by its identifier returns not found. |
| US-05 | Done | #? | As a job seeker, I can change an application's status using the allowed transitions so that I can track its progress accurately. | FR-05 | Must | 2 | Sprint 2 | Given an application in Applied, when I select Interview or Rejected, then the change succeeds. Given an application in Interview, when I select Offer or Rejected, then the change succeeds. When I request any other transition, then the system rejects it and leaves the status unchanged. |
| US-06 | Done | #? | As a job seeker, I can see an application's timestamped status history and days spent in each stage so that I can understand its progress over time. | FR-06, FR-07 | Must | 5 | Sprint 2 | Given an application with status changes, when I view its history, then the initial Applied status and each change appear in order with UTC ISO 8601 timestamps, and each change includes its previous and new status. Given known stage-entry and exit timestamps, when I view stage durations, then each completed stage shows its complete 24-hour periods and the current stage duration is calculated through request time. |
| US-07 | Done | #? | As a job seeker, I can filter applications by status and search by company so that I can quickly find relevant applications. | FR-08, FR-09 | Must | 3 | Sprint 2 | Given applications with different statuses and company names, when I filter by a status, then only exact status matches are returned. When I search for part of a company name using different letter casing, then all and only substring matches are returned regardless of case. |
| US-08 | Done | #? | As a job seeker, I can filter applications by an applied date range so that I can review applications from a specific period. | FR-10 | Should | 2 | Sprint 3 | Given applications with known applied dates, when I filter with a start date, end date, or both, then records on the supplied boundaries are included and records outside them are excluded. When neither date is supplied or the start is after the end, then the request is rejected. |
| US-09 | Done | #? | As a job seeker, I can view, filter, and change application status in the desktop client so that I can manage my pipeline from one interface. | FR-02, FR-05, FR-08, FR-15 | Must | 5 | Sprint 2 | Given the REST API is available, when I open the JavaFX client, then I can view applications, filter by current status, and change status using only transitions accepted by the API. The client obtains application data through the REST API and not through a direct database connection. |
| US-10 | In progress | #? | As a job seeker, I can add and delete applications in the desktop client so that I can maintain my records without using separate tools. | FR-01, FR-04, FR-15 | Must | 3 | Sprint 3 | Given the REST API is available, when I submit a valid application in the JavaFX client, then it is saved and appears in the list. When I delete an existing application in the client, then it disappears from the list and cannot be retrieved by its identifier. |
| US-11 | In progress | #? | As a job seeker, I can set or change an application's follow-up date so that I remember when to contact an employer. | FR-11 | Should | 2 | Sprint 3 | Given an existing application, when I set or change its follow-up date, then the saved date is returned when I view the application. |
| US-12 | In progress | #? | As a job seeker, I can view upcoming and overdue follow-up reminders in the backend and desktop client so that I can act on follow-ups on time. | FR-12 | Should | 5 | Sprint 3 | Given applications with future, current-day, past, and absent follow-up dates, when I request or open reminders, then future and current-day dates appear as upcoming, past dates as overdue, and applications without a date appear in neither list. The JavaFX client displays the backend results. |
| US-13 | Planned | #? | As a job seeker, I can view summary statistics so that I can understand my application activity and interview conversion. | FR-13 | Could | 5 | Sprint 4 | Given applications with applied dates and status histories, when I view the summary, then application counts are grouped by ISO calendar week and the interview conversion rate is the percentage that reached Interview at least once. When there are no applications, the rate is 0%. |
| US-14 | Planned | #? | As a job seeker, I can export my applications to CSV so that I can keep or analyze a portable copy of my records. | FR-14 | Could | 3 | Sprint 4 | Given saved applications, when I export them, then I receive a UTF-8 CSV with a header and one row per application containing company, role title, current status, applied date, notes, job URL, and follow-up date. |

## Traceability

The table maps every functional requirement to one or more backlog stories. Non-functional requirements apply as cross-cutting quality constraints to the relevant stories and system.

| Requirement | Story or stories |
|---|---|
| FR-01 | US-01, US-10 |
| FR-02 | US-02, US-09 |
| FR-03 | US-03 |
| FR-04 | US-04, US-10 |
| FR-05 | US-05, US-09 |
| FR-06 | US-06 |
| FR-07 | US-06 |
| FR-08 | US-07, US-09 |
| FR-09 | US-07 |
| FR-10 | US-08 |
| FR-11 | US-11 |
| FR-12 | US-12 |
| FR-13 | US-13 |
| FR-14 | US-14 |
| FR-15 | US-09, US-10 |

## Sprint summary

| Planned sprint | Stories | Total story points |
|---|---|---:|
| Sprint 1 | US-01, US-02, US-03, US-04 | 9 |
| Sprint 2 | US-05, US-06, US-07, US-09 | 15 |
| Sprint 3 | US-08, US-10, US-11, US-12 | 12 |
| Sprint 4 (planned) | US-13, US-14 | 8 |
| Total | — | 44 |
