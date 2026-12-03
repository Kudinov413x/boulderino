# Above The Clouds – Backend

## Overview

Above the Clouds is an application for bouldering enthusiasts to track climbing sessions, analyze performance, and monitor their progress over time.

The original development name of the application has been `boulderino`, which may still appear throughout the codebase. Both `boulderino` and `Above the Clouds` refer to the same application and can therefore be used interchangeably.

The application goes beyond basic session tracking by providing detailed statistics, personalized performance insights, and visualizations based on a user's climbing history.

This repository contains the backend application, built with Java using a Spring Boot Framework. It offers a REST API to manage climbing sessions and retrieve performance-related data.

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

## Tech Stack

- **Programming Language:** Java 26
- **Backend Framework:** Spring Boot 4.1.2
- **REST API:** Spring WebMVC
- **Persistence:** Spring Data JPA, Hibernate
- **Database:** MariaDB
- **Security:** Spring Security, JSON Web Tokens (JWT)
- **API Documentation:** OpenAPI, Swagger UI
- **Validation:** Spring Boot Validation
- **Build Tool:** Apache Maven (Maven Wrapper)
- **Additional Libraries:** Lombok, JJWT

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

- **User:** Represents a user and stores user-related information. Primarily used for logins and authorization.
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

Make sure the following software is installed:

- **Java JDK 26**
- **MariaDB**
- **Git**

Apache Maven does not need to be installed separately, as the project includes the Maven Wrapper.

### 1. Clone the Repository

```bash
git clone https://github.com/Kudinov413x/boulderino.git
```

```bash
cd boulderino
```

### 2. Create the Database

Start your MariaDB server and create a database named `boulderino`:

```sql
CREATE DATABASE boulderino;
```

The database name can be changed in `src/main/resources/application.properties` if you want to use a different name for your database.

### 3. Configure the Application

The application configuration is defined in `src/main/resources/application.properties`.

**Database Configuration**

The default database connection settings are:

| Property          | Default value                              |
| ----------------- | ------------------------------------------ |
| Database URL      | `jdbc:mariadb://localhost:3306/boulderino` |
| Database username | `root`                                     |
| Database password | Empty                                      |
| Database name     | `boulderino`                               |

The database credentials can be overridden using the environment variables `DB_USERNAME` and `DB_PASSWORD`.

The database must be created manually before starting the application.

**JWT Configuration**

The application uses JSON Web Tokens (JWT) for authentication.

The JWT signing secret must be provided through the `JWT_SECRET` environment variable.

**CORS Configuration**

Cross-Origin Resource Sharing (CORS) is configured in `CorsConfig.java`.

By default, requests from the local Vue.js development server at `http://localhost:5173` are permitted.

Additional frontend origins must be configured when deploying the application to a different environment.

**Database Schema**

Hibernate is configured with `ddl-auto=update`, which automatically updates the database schema based on the application's entity definitions.

This setting is intended for development environments.

### 4. Start the Backend

On Windows:

```bash
mvnw spring-boot:run
```

The Maven Wrapper automatically downloads the configured Maven version if it is not already available.

After startup, the backend REST API is available at:

`http://localhost:8080`

and you can interact with it by using Swagger UI:

`http://localhost:8080/swagger-ui/index.html`

You can also connect your backend to the frontend application and interact with it through the frontend.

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

### Authentication & Security

The backend uses Spring Security and JSON Web Tokens (JWT) to secure the REST API.

- **Authentication:** Users authenticate using their email address and password.
- **Password Security:** Passwords are securely hashed using Spring Security's password encoding mechanism.
- **Token Generation:** After successful authentication, the backend generates a signed JWT containing the user's email address.
- **Token Validation:** Incoming requests are authenticated by validating the JWT signature, expiration time, and user identity.
- **Stateless Authentication:** The application uses stateless session management. Authentication information is provided through the HTTP Authorization header using the Bearer token scheme.
- **Access Control:** Login, registration, and API documentation endpoints are publicly accessible. All other endpoints require authentication.

## Related Repository

- [Boulder Diary – Frontend](https://github.com/Kudinov413x/boulderino-Frontend)

## Future Improvements

- **Improved grip type handling:** Grip types could be implemented using a `HashSet` or `@ElementCollection` to account for different holds used on the same route.
- **Support for multiple grading scales:** Different bouldering gyms use different grading systems. Currently, the application only supports the Fontainebleau grading scale. Supporting multiple scales and implementing a central conversion function would allow grades to be translated into a unified scoring system.
- **AI-assisted boulder creation:** Introduce a feature that allows users to create boulder problems from pictures by analyzing them with AI.
- **Personalized training strategies:** Implement features for individual training strategies and long-term training plans.
- **Further testing and optimization:** Expand test coverage and continuously improve application performance and maintainability.
- **Web Hosting:** Deploy the backend API and database to a remote environment to make the application accessible outside the local development setup.

## Author

Developed as a personal portfolio project to demonstrate skills in frontend and backend development, API integration, database design, and application architecture.
