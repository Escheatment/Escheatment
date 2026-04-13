# Escheatment Platform — MVP

A proof-of-concept platform for aggregating U.S. unclaimed property (escheatment) data, performing fuzzy name matching, and helping users find money owed to them.

**Stack:** React 18 + Spring Boot 3 + H2 (embedded) — no cloud dependencies.

---

## Quick Start

### Prerequisites
- Java 17+ (JDK)
- Node.js 18+ and npm
- Maven 3.8+

### 1. Start the Backend

```bash
cd escheatment-api
mvn spring-boot:run
```

The API starts on **http://localhost:8080**. On first run it auto-loads sample data for CA, TX, and IL.

Useful links:
- API: http://localhost:8080/api/search?name=John+Smith
- H2 Console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:file:./data/escheatment`, user: `sa`, no password)
- Stats: http://localhost:8080/api/stats

### 2. Start the Frontend

```bash
cd escheatment-ui
npm install
npm run dev
```

Opens on **http://localhost:3000**. The Vite dev server proxies `/api` to the Spring Boot backend.

---

## Project Structure

```
escheatment-api/               Spring Boot backend
├── src/main/java/com/escheatment/
│   ├── adapter/               Per-state data connectors
│   │   ├── StateAdapter.java      Interface
│   │   ├── BaseStateAdapter.java  Shared CSV/download logic
│   │   ├── CaliforniaAdapter.java
│   │   ├── TexasAdapter.java
│   │   └── IllinoisAdapter.java
│   ├── config/                CORS, data initializer
│   ├── controller/            REST endpoints
│   │   ├── SearchController.java  GET /api/search
│   │   ├── AdminController.java   POST /api/admin/ingest/{state}
│   │   └── StatsController.java   GET /api/stats
│   ├── model/                 JPA entities + DTOs
│   ├── repository/            Spring Data JPA repos
│   └── service/
│       ├── MatchingEngine.java    Fuzzy search (Jaro-Winkler, Soundex)
│       ├── NameNormalizer.java    Name/address cleanup
│       └── IngestionService.java  Pipeline orchestrator
└── src/main/resources/
    └── application.properties

escheatment-ui/                React frontend
├── src/
│   ├── pages/
│   │   ├── SearchPage.jsx     Name search + results
│   │   └── AdminPage.jsx      Dashboard + ingestion controls
│   ├── components/
│   │   └── ResultCard.jsx     Search result display
│   ├── services/
│   │   └── api.js             Axios API client
│   ├── App.jsx                Router + nav
│   └── index.css              Dark theme styles
└── vite.config.js             Dev server + proxy
```

---

## API Reference

### Search
| Endpoint | Method | Description |
|---|---|---|
| `/api/search?name=John+Smith&state=CA` | GET | Full fuzzy search |
| `/api/search/exact?name=John+Smith` | GET | Exact match only |

### Stats
| Endpoint | Method | Description |
|---|---|---|
| `/api/stats` | GET | Record counts, amounts, state coverage |

### Admin
| Endpoint | Method | Description |
|---|---|---|
| `/api/admin/ingest/{state}` | POST | Trigger ingestion for one state |
| `/api/admin/ingest-all` | POST | Trigger ingestion for all states |
| `/api/admin/jobs` | GET | Recent ingestion job history |
| `/api/admin/adapters` | GET | List registered state adapters |

---

## Using Real Data

Each state adapter checks `./data/raw/{STATE_CODE}/` for CSV files. To use real data:

1. Download CSV from the state's unclaimed property portal
2. Place it in the correct directory:
   ```
   data/raw/CA/california-unclaimed.csv
   data/raw/TX/texas-unclaimed.csv
   data/raw/IL/illinois-unclaimed.csv
   ```
3. Trigger re-ingestion via the Admin dashboard or API:
   ```bash
   curl -X POST http://localhost:8080/api/admin/ingest/CA
   ```

The adapter will auto-detect the CSV and parse it using the state's column mapping.

---

## Adding a New State

1. Create `NewStateAdapter.java` in `adapter/` extending `BaseStateAdapter`
2. Define the CSV column mapping (`Map<String, String>`)
3. Annotate with `@Component` — Spring auto-registers it
4. Restart the backend — the DataInitializer creates the state config entry

---

## Matching Engine

The search pipeline runs in stages, each with decreasing confidence:

1. **Exact** (score ~0.95) — case-insensitive name match
2. **Fuzzy** (score 0.85+) — Jaro-Winkler string similarity
3. **Phonetic** (score ~0.70) — Soundex/Metaphone for spelling variations

Results are deduped and sorted by confidence score.

---

## Migration Path (post-MVP)

- **Database:** H2 → PostgreSQL (swap `application.properties`, add `pg_trgm` for native fuzzy)
- **Search:** Add OpenSearch/Elasticsearch for production-grade matching
- **Deploy:** Dockerize → ECS Fargate + RDS + CloudFront
- **Mobile:** Extract shared React logic → React Native app
- **Auth:** Add Spring Security + Cognito for user accounts
