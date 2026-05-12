# DocuAI — AI-Powered Document & Multimedia Q&A Platform

> **SDE-1 Programming Assignment** — Production-grade full-stack AI application

![Architecture](https://img.shields.io/badge/Backend-Spring%20Boot%203.2-green)
![Frontend](https://img.shields.io/badge/Frontend-React%2018%20+%20Vite-blue)
![AI](https://img.shields.io/badge/AI-Gemini%201.5%20Flash-orange)
![Docker](https://img.shields.io/badge/Docker-Compose-blue)
![Tests](https://img.shields.io/badge/Tests-JUnit%20%7C%20Mockito%20%7C%20Vitest-brightgreen)

---

## 📋 Table of Contents

- [Overview](#overview)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Setup & Installation](#setup--installation)
- [Environment Variables](#environment-variables)
- [Docker Instructions](#docker-instructions)
- [API Documentation](#api-documentation)
- [Testing](#testing)
- [Deployment Guide](#deployment-guide)

---

## Overview

DocuAI is a production-grade AI application that lets users:

1. **Upload** PDF, audio (MP3/WAV/OGG/M4A), and video (MP4/WebM/MOV) files
2. **Chat** with their documents using RAG-powered AI (Gemini 1.5 Flash)
3. **Transcribe** audio/video with Whisper ASR + precise timestamps
4. **Summarize** documents and extract key topics automatically
5. **Navigate** to exact timestamps in audio/video from chat answers
6. **Search** semantically across all documents using vector embeddings

---

## Tech Stack

### Backend
| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2, Java 21 |
| Security | Spring Security + JWT (JJWT 0.12) |
| Database | MongoDB 7.0 |
| Cache | Redis 7.2 |
| AI | Google Gemini 1.5 Flash API |
| Embeddings | Gemini text-embedding-004 |
| Transcription | OpenAI Whisper API |
| PDF | Apache PDFBox 3.0 |
| Streaming | Spring WebFlux SSE |
| Docs | SpringDoc OpenAPI 3 |
| Testing | JUnit 5, Mockito, Spring Boot Test |

### Frontend
| Layer | Technology |
|---|---|
| Framework | React 18 + Vite 5 |
| Styling | Tailwind CSS 3.4 |
| Animation | Framer Motion 11 |
| State | Zustand 4 |
| Data Fetching | TanStack Query v5 |
| HTTP | Axios |
| Markdown | react-markdown + remark-gfm |
| Syntax | react-syntax-highlighter |
| Upload | react-dropzone |
| Testing | Vitest + React Testing Library |

---

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        DocuAI System                         │
│                                                             │
│  ┌──────────┐    ┌──────────────────────────────────────┐  │
│  │          │    │         Spring Boot Backend          │  │
│  │  React   │────│  AuthController  DocumentController  │  │
│  │ Frontend │    │  ChatController  FileController       │  │
│  │          │    │                                       │  │
│  │  Vite    │    │  ┌─────────────────────────────────┐ │  │
│  │  Zustand │    │  │   Service Layer (RAG Pipeline)  │ │  │
│  │  SSE     │    │  │  AuthService  DocumentService   │ │  │
│  │          │    │  │  ChatService  EmbeddingService  │ │  │
│  └──────────┘    │  └────────────┬────────────────────┘ │  │
│                  │               │                        │  │
│                  │  ┌────────────▼────────────────────┐  │  │
│                  │  │          Data Layer             │  │  │
│                  │  │  MongoDB   Redis    VectorStore  │  │  │
│                  │  └─────────────────────────────────┘  │  │
│                  └──────────────────────────────────────┘  │
│                                                             │
│  ┌───────────────────────────────────────────────────────┐ │
│  │                 External Services                      │ │
│  │   Gemini API (Chat + Embeddings)   Whisper API (ASR)  │ │
│  └───────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

### RAG Pipeline Flow
```
User Query
    │
    ▼
Generate Query Embedding (Gemini text-embedding-004)
    │
    ▼
Cosine Similarity Search (VectorChunkRepository)
    │
    ▼
Retrieve Top-K Relevant Chunks
    │
    ▼
Build Context Prompt (System + Context + History + Query)
    │
    ▼
Stream Response (Gemini 1.5 Flash via SSE)
    │
    ▼
Extract Sources + Timestamps
    │
    ▼
Save to Conversation History
```

---

## Project Structure

```
docuai/
├── backend/
│   ├── src/main/java/com/docuai/
│   │   ├── config/         # Security, async, Redis config
│   │   ├── controller/     # REST endpoints
│   │   ├── dto/            # Request/Response DTOs
│   │   ├── entity/         # MongoDB documents
│   │   ├── exception/      # Global exception handling
│   │   ├── repository/     # MongoDB repositories
│   │   ├── security/       # JWT provider, filters
│   │   ├── service/        # Business logic
│   │   │   └── impl/       # Service implementations
│   │   └── util/           # Helpers
│   ├── src/test/           # JUnit + Integration tests
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   │   ├── chat/       # MessageBubble, ConversationList
│   │   │   ├── layout/     # AppLayout, Sidebar
│   │   │   ├── media/      # MediaPlayer
│   │   │   └── upload/     # UploadModal (drag & drop)
│   │   ├── pages/          # Landing, Auth, Dashboard, Chat, Docs, Settings
│   │   ├── services/       # API layer (axios + SSE)
│   │   ├── store/          # Zustand stores
│   │   ├── types/          # TypeScript interfaces
│   │   └── utils/          # Format helpers
│   ├── Dockerfile
│   ├── nginx.conf
│   └── vite.config.ts
│
├── docker/
│   └── mongo-init.js       # MongoDB indexes + collections
├── .github/
│   └── workflows/
│       └── ci-cd.yml       # GitHub Actions CI/CD
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## Setup & Installation

### Prerequisites
- Java 21+
- Node.js 20+
- MongoDB 7+ (or Docker)
- Redis 7+ (or Docker)
- Maven 3.9+

### 1. Clone and configure
```bash
git clone https://github.com/your-org/docuai.git
cd docuai
cp .env.example .env
# Edit .env with your API keys
```

### 2. Start Backend
```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run
# Runs on http://localhost:8080
```

### 3. Start Frontend
```bash
cd frontend
npm install
npm run dev
# Runs on http://localhost:5173
```

---

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `GEMINI_API_KEY` | ✅ | Google AI Studio API key |
| `OPENAI_API_KEY` | ⚠️ Optional | For Whisper transcription (falls back to mock) |
| `JWT_SECRET` | ✅ | Min 256-bit secret for token signing |
| `MONGODB_URI` | ✅ | MongoDB connection string |
| `REDIS_HOST` | ✅ | Redis hostname |
| `STORAGE_LOCAL_PATH` | ✅ | File upload directory |

Get your Gemini API key: https://aistudio.google.com/app/apikey

---

## Docker Instructions

### Quick Start (recommended)
```bash
# 1. Copy and configure env
cp .env.example .env
nano .env   # Add GEMINI_API_KEY

# 2. Build and start all services
docker compose up --build -d

# 3. Access application
open http://localhost:3000     # Frontend
open http://localhost:8080/swagger-ui.html  # API docs
```

### Individual service management
```bash
docker compose logs -f backend      # Backend logs
docker compose logs -f frontend     # Frontend logs
docker compose restart backend      # Restart service
docker compose down -v              # Stop + remove volumes
```

### Production override
```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

---

## API Documentation

Swagger UI available at: `http://localhost:8080/swagger-ui.html`

### Core Endpoints

#### Authentication
```
POST /api/v1/auth/register   - Register new user
POST /api/v1/auth/login      - Login, get JWT tokens
POST /api/v1/auth/refresh    - Refresh access token
```

#### Documents
```
POST   /api/v1/documents/upload     - Upload file (multipart)
GET    /api/v1/documents            - List user documents
GET    /api/v1/documents/{id}       - Get document details
DELETE /api/v1/documents/{id}       - Delete document
POST   /api/v1/documents/{id}/summarize  - Generate summary
```

#### Chat (RAG)
```
POST   /api/v1/chat                     - Non-streaming chat
POST   /api/v1/chat/stream              - SSE streaming chat
GET    /api/v1/chat/conversations       - List conversations
GET    /api/v1/chat/conversations/{id}  - Get conversation
DELETE /api/v1/chat/conversations/{id}  - Delete conversation
```

### Chat Request Example
```json
POST /api/v1/chat/stream
Authorization: Bearer <token>
Content-Type: application/json

{
  "message": "What are the main topics in the uploaded document?",
  "conversationId": "optional-existing-conv-id",
  "documentIds": ["doc-id-1", "doc-id-2"],
  "stream": true
}
```

---

## Testing

### Backend Tests
```bash
cd backend

# Run all tests
mvn test

# With coverage report
mvn verify
open target/site/jacoco/index.html

# Specific test class
mvn test -Dtest=AuthServiceTest
mvn test -Dtest=AuthControllerIntegrationTest
```

### Frontend Tests
```bash
cd frontend

# Run tests
npm run test

# With coverage
npm run test:coverage

# Watch mode
npm test -- --watch
```

### Test Coverage Goals
- Backend: 95%+ (JUnit + Mockito + Integration)
- Frontend: 80%+ (Vitest + RTL)

---

## Deployment Guide

### AWS EC2 / DigitalOcean

```bash
# On server
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git

# Clone repo
git clone https://github.com/your-org/docuai.git
cd docuai
cp .env.example .env && nano .env

# Start
docker compose up -d --build

# SSL with Let's Encrypt (optional)
sudo apt install certbot
certbot certonly --standalone -d yourdomain.com
```

### GitHub Actions Secrets Required
| Secret | Value |
|---|---|
| `DEPLOY_HOST` | Server IP or hostname |
| `DEPLOY_USER` | SSH username |
| `DEPLOY_SSH_KEY` | Private SSH key |

---

## Known Limitations & Roadmap

- **Vector Search**: Uses in-memory cosine similarity (MongoDB). For production scale, integrate Pinecone or Weaviate.
- **File streaming**: Large files (>100MB) may timeout on free-tier deployments. Tune `proxy_read_timeout`.
- **Whisper**: Requires valid OpenAI API key. Falls back to mock transcription otherwise.

### Planned
- [ ] Pinecone/Weaviate integration
- [ ] Multi-language support
- [ ] Team/workspace collaboration
- [ ] S3 storage backend
- [ ] PDF annotation viewer

---

## License

MIT License — Built for educational/assignment purposes.
