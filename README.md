# StudyBuddy 📚

An AI study assistant built with **Java Servlets + SQLite**. Upload your lecture notes (PDF / TXT / MD),
ask questions and get answers **with page citations**, or generate practice quizzes from your notes.

## Features
- Upload notes (PDF, TXT, Markdown) or paste text; stored in a database
- Chat that answers from your notes using BM25 search, with `[1] [2]` citations and a "Sources" panel
- Quiz generator: multiple-choice questions strictly from your notes, with an answer key
- Conversation history saved per browser session
- Light/dark theme and accent colours, responsive layout
- API key stays on the server (never sent to the browser)

## Architecture
```mermaid
flowchart LR
    B[Browser: HTML / CSS / JS] -->|JSON / multipart| S[Servlets /api/*]
    S --> SV[Services: NoteService, RagService]
    SV --> D[DAOs: Document, Chunk, Chat]
    D --> DB[(SQLite)]
    SV --> L[AnthropicClient]
    L --> API[Anthropic API]
```

## Database design (ER diagram)
```mermaid
erDiagram
    documents ||--o{ chunks : contains
    documents {
        int id PK
        text name
        text uploaded_at
    }
    chunks {
        int id PK
        int doc_id FK
        int page
        text text
    }
    chat_history {
        int id PK
        text session_id
        text role
        text content
        text created_at
    }
```
Schema: [`src/main/resources/schema.sql`](src/main/resources/schema.sql). Deleting a document cascades to its chunks.

## Project structure
```
src/main/java/com/studybuddy/
  model/     records: Document, Chunk, ChatMessage, SearchHit, PageText, ChatAnswer
  dao/       JDBC data access: DocumentDao, ChunkDao, ChatDao
  service/   Chunker, Bm25Search, TextExtractor, NoteService, RagService, LlmClient, AnthropicClient
  servlet/   AppInitializer, UploadServlet, DocumentsServlet, ChatServlet, QuizServlet
  util/      DBConnection, Http, DataAccessException
src/main/resources/schema.sql
src/main/webapp/   index.html, css/style.css, js/app.js
src/test/java/     ChunkerTest, Bm25SearchTest, DaoAndServiceTest
```

## Requirements
- JDK 17+
- Maven 3.8+
- An Anthropic API key

## How to run
```bash
# 1. set your API key
#    Windows (CMD):        set ANTHROPIC_API_KEY=sk-ant-...
#    Windows (PowerShell): $env:ANTHROPIC_API_KEY="sk-ant-..."
#    Linux / macOS:        export ANTHROPIC_API_KEY=sk-ant-...

# 2. start the app
mvn jetty:run

# 3. open http://localhost:8080
```
Optional env vars: `ANTHROPIC_MODEL` (default `claude-sonnet-5-5`), `STUDYBUDDY_DB_URL` (default `jdbc:sqlite:studybuddy.db`).

## Run the tests
```bash
mvn test
```

## REST API
| Method | Path | Purpose |
|---|---|---|
| POST | `/api/upload` | Upload files (`files`) and/or pasted text (`paste`) |
| GET | `/api/documents` | List uploaded notes |
| DELETE | `/api/documents?id=N` | Delete a note and its chunks |
| POST | `/api/chat` | `{sessionId, question, useNotes}` → answer + sources |
| GET / DELETE | `/api/chat?sessionId=` | Load / clear chat history |
| POST | `/api/quiz` | `{topic, count}` → generated quiz |

## Team
| Name | Role |
|---|---|
| _Add name_ | _e.g. Backend & database_ |
| _Add name_ | _e.g. Frontend & UI/UX_ |
| _Add name_ | _e.g. Testing & documentation_ |

## Screenshots
_Add screenshots of the Chat tab, Notes tab and Quiz here (`docs/` folder)._
