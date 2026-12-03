# Above The Clouds – Frontend

## Overview

Above the Clouds is an application for bouldering enthusiasts to track climbing sessions, analyze performance, and monitor their progress over time.

The original development name of the application has been `boulderino`, which may still appear throughout the codebase. Both `boulderino` and `Above the Clouds` refer to the same application and can therefore be used interchangeably.

The application goes beyond basic session tracking by providing detailed statistics, personalized performance insights, and visualizations based on a user's climbing history.

This repository contains the frontend application, built with Vue.js. It communicates with a separate backend REST API to manage climbing sessions and retrieve performance-related data.

## Screenshots

**Dashboard**

![Dashboard](docs/screenshots/ATC_DashBoard1.PNG)

**Creating Boulder Routes**

![Creating Boulder Routes](docs/screenshots/ATC_CreatingNewBoulder.PNG)

**In-depth Performance Analysis based on Attributes**

![In-depth Performance Analysis](docs/screenshots/ATC_ProgressView6.PNG)

**Insights & Highlights**

![Insights & Highlights](docs/screenshots/ATC_SessionStats3.PNG)

For a complete visual overview and more detailed explanation of all application views and features, see the [Screenshot Gallery](docs/screenshots/README.md).

## Features

The backend provides the REST API and business logic for the Above the Clouds bouldering diary application.

- **Authentication & User Management:** User registration, login, and user-related operations. Authentication and authorization are handled using Spring Security and JSON Web Tokens (JWT).
- **Bouldering Session Management:** Create, retrieve, update, and manage bouldering sessions.
- **Boulder & Attempt Management:** Manage boulders and track individual climbing attempts.
- **Statistics & Performance Analysis:** Aggregate climbing data and provide statistics about user performance and activity.
- **Progress Tracking:** Analyze climbing progress over time and provide data for progress visualizations.
- **Session Classification:** Classify and evaluate bouldering sessions based on recorded session data.
- **Highlights & Insights:** Generate session highlights and personalized insights based on climbing activity.
- **Data Validation:** Validate incoming request data to ensure data consistency.
- **REST API Documentation:** Provide interactive API documentation through OpenAPI and Swagger UI.

## Tech Stack

- **Frontend:** Vue.js, TypeScript, Vite
- **Backend:** Java 26, Spring Boot 4.1.2 (Spring Web, Spring Security), Spring Data JPA (Hibernate), Maven
- **Database:** MariaDB
- **API:** REST (Spring WebMVC)

## Architecture

The application is divided into two separate repositories:

- **Frontend:** Vue.js application responsible for the user interface and user interactions.
- **Backend:** Java Spring Boot REST API responsible for business logic, data processing, and database communication.

The frontend communicates with the backend through HTTP requests to retrieve, create, and manage application data.

The following diagram illustrates the overall system architecture
and the communication between frontend, backend and database.

![Boulder Diary System Architecture](docs/architecture/ATC_ComponentDiagram.svg)

## Data Model

The backend uses four main entities to represent the core data of the bouldering diary:

- **User:** Represents an user and stores user-related information. Primarily used for logins and authorization.
- **Session:** Represents a bouldering session and contains information about an individual training or climbing session.
- **Boulder:** Represents a climbing problem with its associated attributes.
- **Attempts:** Represents individual attempts made by a user on a boulder within a session.

### Boulder Attributes

Boulder characteristics are represented using Java enums to ensure consistent and predefined values:

- **Grade:** Difficulty level of a boulder.
- **WallAngle:** Inclination or angle of the climbing wall.
- **Climbing Style:** Climbing style used to climb a boulder route.
- **RouteCharacter:** Characteristic of a boulder problem.
- **GripType:** Type of holds used on a boulder.

## Installation & Setup

### Prerequisites

- Build Tool: Apache Maven über Maven Wrapper
- Maven Version: 3.9.16
- Maven Wrapper Version: 3.3.4
- Java: JDK 26 laut deiner pom.xml
- Windows: mvnw.cmd
- Linux/macOS: ./mvnw

### Installation

Clone the repository:

```bash
git clone https://github.com/Kudinov413x/boulderino-Frontend
```

Navigate to the project directory:

```bash
cd boulderino-Frontend
```

Install the dependencies:

```bash
npm ci
```

### Configuration

The frontend communicates with the Spring Boot backend through a centralized API configuration.

The backend API URL is currently defined in `src/services/api.ts`:

```typescript
const API_URL = "http://localhost:8080";
```

By default, the frontend expects the backend to be running locally on port `8080`.

If the backend is hosted at a different address or port, update the `API_URL` constant accordingly.

### Run the Development Server

```bash
npm run dev
```

Vite will display the local development URL in the terminal.

## Desktop Application (Windows)

In addition to the development setup, Above the Clouds is available as a standalone Windows desktop application built with Electron.

The application bundles all required components:

- **Frontend:** Vue.js application
- **Backend:** Java Spring Boot REST API
- **Database:** MariaDB

The backend and database are automatically started when launching the desktop application. Users do not need to manually start individual components or configure the development environment.

### Installation

A prebuilt Windows installer (`.exe`) is available through GitHub Releases.

**[Download the latest Windows release](https://github.com/Kudinov413x/boulderino-Frontend/releases/latest)**

To install the application:

1. Download the Windows installer (`.exe`).
2. Run the installer and follow the installation instructions.
3. Launch Above the Clouds using the desktop shortcut.

After installation, the application can be used directly without manually starting the frontend, backend, or database.

## API Documentation

The backend provides a RESTful API that enables communication between the Vue.js frontend and the Spring Boot application.

The API supports the management of climbing sessions, user-related data, and individualized performance feedback.

### API Features

- REST endpoints for application data
- JSON-based request and response handling
- DTO-based data transfer
- Token-based authentication using Spring Security
- Centralized request validation and error handling

### Interactive API Documentation

The API documentation is generated using OpenAPI and Swagger UI.

After starting the backend locally, the interactive Swagger UI is available at:

`http://localhost:8080/swagger-ui/index.html`

It provides an overview of the available REST endpoints and allows users to send requests and test the API directly.

The OpenAPI specification is available at:

`http://localhost:8080/v3/api-docs`

It provides machine-readable API specification as JSON.

## Related Repository

- [Boulder Diary – Backend](https://github.com/Kudinov413x/boulderino)

## Future Improvements

- **Improved grip type handling:** Grip types could be implemented using a `HashSet` or `@ElementCollection` to account for different holds used on the same route.
- **Support for multiple grading scales:** Different bouldering gyms use different grading systems. Currently, the application only supports the Fontainebleau grading scale. Supporting multiple scales and implementing a central conversion function would allow grades to be translated into a unified scoring system.
- **AI-assisted boulder creation:** Introduce a feature that allows users to create boulder problems from pictures by analyzing them with AI.
- **Personalized training strategies:** Implement features for individual training strategies and long-term training plans.
- **Further testing and optimization:** Expand test coverage and continuously improve application performance and maintainability.
- **Web Hosting:** Deploy the frontend and backend to a web server and connect them to a remotely hosted database to make the application accessible as a web service.
- **Mobile-responsive layouts:** In case of web hosting, the user interface should be adapted for mobile devices to ensure a consistent user experience across different screen sizes. Initial groundwork for responsive layouts is already present in the codebase, but further adjustments are needed.

## Author

Developed as a personal portfolio project to demonstrate skills in frontend and backend development, API integration, database design, and application architecture.
