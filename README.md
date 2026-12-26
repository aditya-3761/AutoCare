# AutoCare – Vehicle Maintenance Management System

AutoCare is a full-stack vehicle maintenance management application built with **Spring Boot**, **React**, and **MySQL**. It brings common workshop operations together, including customer and vehicle management, appointment scheduling, mechanic assignment, service records, inventory, invoicing, payments, and feedback.

> **Project status:** The frontend and backend have been run and manually verified locally. Deployment details and screenshots can be added here when available.

## Table of contents

- [Features](#features)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Application architecture](#application-architecture)
- [Prerequisites](#prerequisites)
- [Local setup](#local-setup)
- [Running the application](#running-the-application)
- [Testing](#testing)
- [Security notes](#security-notes)
- [Future improvements](#future-improvements)

## Features

### Administration and workshop operations

- Dashboard and reporting views
- Customer and vehicle management
- Appointment management
- Mechanic management and assignment
- Service catalogue and service categories
- Service records and inspection workflows
- Additional-work requests and approvals
- Parts and inventory management, including inventory transactions
- Invoice generation and payment management
- Customer feedback and maintenance reminders

### Customer and mechanic workflows

- JWT-based authentication
- Role-based access for protected application areas
- Customer-facing portal/dashboard
- Mechanic-facing dashboard
- Vehicle and appointment workflows
- Service progress and related records

*The screens and permissions available to each role are determined by the implemented application configuration.*

## Technology stack

| Area | Technologies |
|---|---|
| Backend | Java 27, Spring Boot 4.2.0, Maven |
| Backend APIs | Spring MVC, Spring Data JPA, Bean Validation |
| Security | Spring Security, JWT |
| Database | MySQL |
| Frontend | React 18, JavaScript, Vite 6 |
| Routing and API calls | React Router 6, Axios |
| UI and reporting | CSS, Recharts, Lucide React |
| Document generation | jsPDF, jsPDF AutoTable |
| Backend tests | JUnit / Spring Boot test dependencies |

## Project structure

```text
AutoCare/
├── Autocare-backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/autocare/backend/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── exception/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── mvnw / mvnw.cmd
│
├── autocare-frontend/
│   ├── public/
│   ├── src/
│   │   ├── api/
│   │   ├── assets/
│   │   ├── components/
│   │   ├── layouts/
│   │   ├── pages/
│   │   └── styles/
│   ├── package.json
│   └── vite.config.js
│
└── .gitignore
```

## Application architecture

The application uses a layered backend and a separate React frontend.

```text
User (Browser)
     |
     v
React frontend (Vite)
     |
     | HTTP requests / JSON
     v
Spring Boot REST controllers
     |
     v
Service layer (business logic)
     |
     v
Spring Data JPA repositories
     |
     v
MySQL database
```

The backend applies Spring Security and JWT authentication to protected requests. The frontend communicates with the backend through its API client.

## Prerequisites

- Java **27** (or the compatible JDK configured for this project)
- Maven, or the Maven wrapper included in the backend folder
- MySQL Server
- Node.js and npm

## Local setup

### 1. Clone the repository

```bash
git clone https://github.com/aditya-3761/AutoCare.git
cd AutoCare
```

### 2. Create the MySQL database

```sql
CREATE DATABASE autocare_db;
```

The current datasource URL is:

```text
jdbc:mysql://localhost:3306/autocare_db
```

If your MySQL host, port, or database name differs, update the backend configuration.

### 3. Configure backend environment variables

The backend configuration expects these environment variables:

| Variable | Purpose |
|---|---|
| `DB_USERNAME` | MySQL username |
| `DB_PASSWORD` | MySQL password |
| `JWT_SECRET` | Secret used to sign JWTs |
| `ADMIN_PIN` | Admin PIN configured for the application |

Set these variables in your operating system or in the IntelliJ run configuration. Use your own values; **never commit real credentials or secrets**.

The backend's default port is **6870**.

### 4. Install frontend dependencies

From the repository root:

```bash
cd autocare-frontend
npm install
```

## Running the application

### Start the backend

From the repository root:

**Windows PowerShell**

```powershell
cd Autocare-backend
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**

```bash
cd Autocare-backend
./mvnw spring-boot:run
```

Alternatively, open the backend `pom.xml` in IntelliJ IDEA and run:

`com.autocare.backend.Project1AutocareApplication`

The backend listens on port **6870** by default.

### Start the frontend

Open another terminal:

```bash
cd autocare-frontend
npm run dev
```

Vite prints the local development URL in the terminal (commonly `http://localhost:5173/`).

## Testing

Run the backend test suite from the backend directory:

**Windows PowerShell**

```powershell
.\mvnw.cmd test
```

**macOS / Linux**

```bash
./mvnw test
```

Build the frontend for production:

```bash
cd autocare-frontend
npm run build
```

The repository includes backend test classes. A dedicated frontend automated test suite was not included in the project files reviewed for this README.

## Security notes

- Keep database passwords, JWT signing keys, admin PINs, and other credentials outside source control.
- Configure secrets through environment variables or secure deployment configuration.
- Do not commit local `.env` files. The frontend `.env.example` should contain placeholders only.
- If a credential has ever been committed or shared, rotate it. Removing it from the latest file does not erase it from previous Git commits.
- Use HTTPS and production-appropriate database, CORS, and security settings when deploying.

## Future improvements

Possible next steps include OpenAPI/Swagger documentation, pagination and sorting, broader backend integration tests, frontend automated tests, CI workflows, and deployment configuration.

## Author

**Aditya Tayal**

- GitHub: [aditya-3761](https://github.com/aditya-3761)
- Repository: [AutoCare](https://github.com/aditya-3761/AutoCare)

---

If you find an issue or have a suggestion, please open an issue in the repository.
