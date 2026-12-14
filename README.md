# MindBloom AI 🌸

**An AI-powered wellness companion for Android**

**Project status:** Working prototype — proposed for team evaluation.

MindBloom AI is a wellness application that helps users track their daily moods, reflect on their experiences, and access supportive AI-powered wellness information.

The project combines a Kotlin Android application, an ASP.NET Core REST API, a MySQL database, and a planned Python-based AI service.

## Project Objectives

- Encourage daily emotional self-reflection.
- Provide a private, authenticated mood journal.
- Help users identify wellness patterns over time.
- Offer practical, non-diagnostic AI wellness guidance.
- Demonstrate mobile, backend, database, authentication, prompt engineering, and RAG integration.

## Technology Stack

| Layer | Technology |
|---|---|
| Mobile | Kotlin, Android XML, ViewBinding |
| HTTP Client | Retrofit, OkHttp |
| Backend | ASP.NET Core / C# |
| Database | MySQL |
| ORM | Entity Framework Core |
| Authentication | JWT Bearer |
| Password Security | ASP.NET Core PasswordHasher |
| Android Session Storage | Android Keystore + AES-GCM |
| AI Service (in progress) | Python, FastAPI |
| Hosted LLM (planned) | OpenRouter |
| RAG (planned) | Curated wellness knowledge base |

## Implemented Features

### User Authentication

- User registration with server-side validation.
- Secure password hashing.
- JWT login and protected endpoints.
- Encrypted Android session persistence.
- Automatic session restoration.
- Logout and expired-session handling.

### Mood Tracking

- Create mood entries.
- View personal mood history.
- Edit existing entries.
- Delete entries with confirmation.
- Record mood, stress level, energy level, and optional reflections.
- Automatically refresh the mood history after changes.

### Security and Data Integrity

- User-specific access controls.
- Cross-user access prevention.
- Database foreign-key constraints.
- Input validation.
- Protected REST API endpoints.
- Graceful handling of network failures.

## AI Features — In Development

The planned AI assistant will support:

- General wellness questions.
- Prompt-engineered supportive responses.
- Retrieval-augmented generation using curated wellness documents.
- Source attribution for retrieved information.
- Responsible handling of sensitive wellness questions.

MindBloom is not intended to diagnose medical or mental-health conditions or replace professional healthcare services.

## Project Structure

```text
MindBloomAI/
├── android/               # Kotlin Android application
├── backend/               # ASP.NET Core API
│   └── MindBloom.Api/
├── ai-service/            # Python AI service (in progress)
│   ├── app/
│   ├── knowledge/
│   └── tests/
└── README.md
```

## Development Setup

### Prerequisites

- Android Studio and Android SDK
- Compatible JDK for the installed Android Gradle Plugin
- .NET 10 SDK
- MySQL
- Python 3.14 (AI-service environment under evaluation)
- Git

### Backend

From the `backend` directory, restore and build the solution:

```powershell
dotnet restore
dotnet build
```

Configure the MySQL connection and JWT signing key using ASP.NET Core User Secrets or another approved secret-management mechanism.

Apply the existing EF Core migrations using the configured development database.

Start the API from the `MindBloom.Api` project directory:

```powershell
dotnet run --urls http://127.0.0.1:5000
```

The local health endpoint is:

`http://127.0.0.1:5000/api/health`

### Android

From the `android` directory:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is generated under:

`app/build/outputs/apk/debug/`

For physical-device development, ADB reverse can forward Android port 5000 to the local ASP.NET Core backend:

```powershell
adb reverse tcp:5000 tcp:5000
```

When multiple devices are connected, specify the correct device serial or transport ID.

The debug API base URL is configured through Gradle BuildConfig.

### AI Service

From the `ai-service` directory:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
```

Install the AI-service dependencies according to the project's requirements file once finalized.

Copy `.env.example` to `.env` and provide your own API credentials.

Never commit `.env`, passwords, JWT signing keys, or other secrets.

## API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Health check |
| POST | `/api/auth/register` | User registration |
| POST | `/api/auth/login` | Authentication |
| GET | `/api/auth/me` | Authenticated profile |
| GET | `/api/moods` | Retrieve mood history |
| GET | `/api/moods/{id}` | Retrieve one mood |
| POST | `/api/moods` | Create mood |
| PUT | `/api/moods/{id}` | Update mood |
| DELETE | `/api/moods/{id}` | Delete mood |

MoodLog endpoints require authentication and enforce record ownership.

## Development Status

- [x] ASP.NET Core backend
- [x] MySQL integration and migrations
- [x] User registration and JWT authentication
- [x] Android registration and login
- [x] Encrypted Android session storage
- [x] Full Android MoodLog CRUD
- [x] User-isolation and regression testing
- [ ] AI wellness chatbot
- [ ] Prompt engineering evaluation
- [ ] RAG knowledge base
- [ ] Android AI chat interface
- [ ] Shared HTTPS deployment
- [ ] Team integration and acceptance testing

## Collaboration

This repository is currently a prototype and has not yet been approved as the team's official implementation baseline.

If selected, the team will use feature branches, pull requests, code reviews, and documented API contracts to coordinate development.

Suggested workstreams include Android, ASP.NET Core, AI/RAG, database, testing, and deployment.

## Privacy and Safety

Mood journals may contain sensitive personal information.

The application should minimize unnecessary data collection, protect stored information, and obtain appropriate consent before sending personal journal content to external AI providers.

The AI assistant provides general wellness information and must not be represented as a medical or mental-health professional.

## License

No open-source license has been selected. All rights reserved unless the project owners decide otherwise.
