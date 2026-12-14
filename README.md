# 🐺 Werewolf Online — Real-Time Multiplayer Backend & Game Engine

[![Java 21](https://img.shields.io/badge/Java-21%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot 3.3.5](https://img.shields.io/badge/Spring_Boot-3.3.5-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring_Security-6.x-6DB33F?style=for-the-badge&logo=spring-security&logoColor=white)](https://spring.io/projects/spring-security)
[![WebSocket / STOMP](https://img.shields.io/badge/WebSocket-STOMP-010101?style=for-the-badge&logo=socketdotio&logoColor=white)](https://spring.io/guides/gs/messaging-stomp-websocket/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

An authoritative, real-time multiplayer backend and game engine for **Werewolf / Mafia** built with **Java 21**, **Spring Boot 3**, **STOMP WebSockets**, and **PostgreSQL**. Designed with high concurrency safety, strict secret information privacy, server-authoritative state management, and automated phase countdown timers.

---

## 🌟 Key Features

- **🔐 Stateless JWT Authentication:** BCrypt password hashing, Spring Security 6 filter chain, and custom `JwtAuthenticationFilter`.
- **🏰 Dynamic Lobby System:** Host rooms, generate unique 6-character alphanumeric room codes (e.g. `ABC123`, `QCGQS5`), enforce min/max player limits, and handle dynamic host promotions.
- **⚙️ Server-Authoritative State Machine:** Day/Night cycle transitions, role validations, and victory determinations calculated strictly on the backend.
- **🎭 Balanced Role Distribution:** Automatic role assignment engine balancing **Werewolves**, **Villagers**, **Doctors** (shields victims), and **Detectives** (investigates suspects) based on player count.
- **⚡ Real-Time STOMP WebSockets:** Sub-millisecond event broadcasting for public announcements, living-player daytime chat, private werewolf coordination channels, and user-targeted private queues.
- **⏱️ Automated Server Timers:** Scheduled execution threads (`ScheduledExecutorService`) enforcing strict 30s Night, 60s Discussion, and 30s Voting countdowns with automatic phase advancement upon expiry.
- **🛡️ Information Masking & Anti-Cheat:** Living players' secret roles are masked from network responses; only the server knows all identities. Dead players are blocked from ghost-chatting.
- **🏆 Leaderboards & Match History:** Persistent records in PostgreSQL tracking player wins, matches played, win rates, and recent match statistics.
- **🎨 Atmospheric Frontend Client:** Self-contained glassmorphism single-page client built with HTML5, Vanilla CSS3, and JavaScript (SockJS + STOMP.js).

---

## 🏗️ Architecture & Technical Highlights

```
                       ┌─────────────────────────────────────────┐
                       │           Connected Players             │
                       │     (Browser / STOMP WebSockets)        │
                       └───────────────────▲─────────────────────┘
                                           │
                        WebSocket Frames   │   STOMP Subscriptions
                        (/app/...)         │   (/topic/..., /user/...)
                                           ▼
┌────────────────────────────────────────────────────────────────────────────────────┐
│                                SPRING BOOT BACKEND                                 │
│                                                                                    │
│   ┌─────────────────────┐   ┌────────────────────────┐   ┌─────────────────────┐  │
│   │   REST Controllers  │   │  WebSocket Controller  │   │ Security & JWT Auth │  │
│   │   (Auth, Room, Game)│   │   (Actions, Live Chat) │   │ (Filter, Provider)  │  │
│   └──────────┬──────────┘   └───────────┬────────────┘   └──────────┬──────────┘  │
│              │                          │                           │             │
│              ▼                          ▼                           ▼             │
│   ┌────────────────────────────────────────────────────────────────────────────┐  │
│   │                     GAME ENGINE & SERVICE LAYER                            │  │
│   │  - GameEngineService: Per-Game Synchronized Locks & State Transitions      │  │
│   │  - GameTimerService: ScheduledExecutorService for Automated Timers         │  │
│   │  - RoleDistributor: Balanced Cryptographic Role Allocator                  │  │
│   │  - GameEventPublisher: SimpMessagingTemplate Multi-Channel Broadcaster     │  │
│   └───────────────────────────────┬────────────────────────────────────────────┘  │
│                                   │                                               │
└───────────────────────────────────┼───────────────────────────────────────────────┘
                                    │
               ┌────────────────────┴───────────────────┐
               ▼                                        ▼
    ┌──────────────────────┐                 ┌──────────────────────┐
    │  IN-MEMORY STATE     │                 │   POSTGRESQL DB      │
    │  - Active Games      │                 │  - users             │
    │  - Live Night Votes  │                 │  - game_rooms        │
    │  - Sub-second Timers │                 │  - room_players      │
    │  - Active Channels   │                 │  - game_results      │
    └──────────────────────┘                 └──────────────────────┘
```

---

## 🔄 Game State Machine

```mermaid
stateDiagram-v2
    [*] --> WAITING_FOR_PLAYERS: Host creates room
    WAITING_FOR_PLAYERS --> WAITING_FOR_PLAYERS: Players join (4 to 12)
    WAITING_FOR_PLAYERS --> ROLE_ASSIGNMENT: Host starts game
    ROLE_ASSIGNMENT --> NIGHT: Roles distributed
    
    state "Night Phase (30s)" as NIGHT {
        [*] --> CollectNightActions
        CollectNightActions --> WerewolfKillVote
        CollectNightActions --> DoctorProtection
        CollectNightActions --> DetectiveInvestigation
    }
    
    NIGHT --> NIGHT_RESULT: Timer expires or actions complete
    NIGHT_RESULT --> DAY_DISCUSSION: Body discovered / Doctor shield applied
    
    state "Day Discussion (60s)" as DAY_DISCUSSION {
        [*] --> PublicDebate
        PublicDebate --> ShareTheories
    }
    
    DAY_DISCUSSION --> DAY_VOTING: Timer expires
    
    state "Day Voting (30s)" as DAY_VOTING {
        [*] --> CastVotes
        CastVotes --> ValidateVotes
    }
    
    DAY_VOTING --> VOTE_RESULT: Timer expires
    VOTE_RESULT --> CHECK_WINNER: Player eliminated / Tie declared
    
    state CHECK_WINNER <<choice>>
    CHECK_WINNER --> GAME_OVER: Alive Werewolves == 0 (Villagers Win)<br>OR Alive Werewolves >= Non-Werewolves (Werewolves Win)
    CHECK_WINNER --> NIGHT: Game continues (Round + 1)
    
    GAME_OVER --> [*]: Match Result saved to PostgreSQL
```

---

## 🧠 Backend Engineering Decisions (Interview Deep Dive)

### 1. Concurrency & Race Condition Strategy
In multiplayer games, multiple players cast votes simultaneously. If handled without synchronization, concurrent map updates can cause lost updates or inconsistent phase transitions.
- **Solution:** A fine-grained, per-room locking mechanism using `ConcurrentHashMap`:
  ```java
  private final Map<String, Object> gameLocks = new ConcurrentHashMap<>();
  private Object getLock(String roomCode) {
      return gameLocks.computeIfAbsent(roomCode, k -> new Object());
  }
  ```
- **Benefit:** Operations within the same match are serialized cleanly (`synchronized (getLock(roomCode))`), preventing race conditions, while different game rooms execute concurrently across CPU cores without blocking each other.

### 2. State Partitioning: PostgreSQL vs. In-Memory
- **In PostgreSQL (Persistent Data):** User accounts & credentials (`users`), room metadata (`game_rooms`), room memberships (`room_players`), and completed match statistics (`game_results`).
- **In Memory (Active Real-Time State):** High-frequency ephemeral data such as active round countdown timers, live werewolf target votes, doctor shields, and live WebSocket sessions. This eliminates disk I/O bottlenecks during active rounds.

### 3. Server Authority & Anti-Cheat Information Masking
Clients are never trusted with sensitive game decisions or private data:
- Living players' secret roles are **sanitized** in `PublicPlayerDTO`.
- Werewolf teammate identities are injected **only** into `PrivatePlayerDTO` for verified Werewolves.
- Detective investigation results are sent exclusively to the detective's private queue: `/user/{username}/queue/private`.
- Dead players are strictly blocked from voting or sending chat messages during active matches.

### 4. Server-Authoritative Countdown Timers
Phase timers are driven by Spring's `ScheduledExecutorService`:
- When a phase begins (e.g. 30s Night), the server schedules an automated task.
- If the timer expires, the server automatically tallies votes, applies actions, executes results, and initiates the next phase.
- Clients display a synchronized visual timer bar, but the server remains the authoritative clock.

---

## 📡 REST API & WebSocket Reference

### Authentication APIs
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user | No |
| `POST` | `/api/auth/login` | Login and retrieve JWT Bearer token | No |
| `GET` | `/api/auth/me` | Get current authenticated user profile | Yes (Bearer) |

### Lobby & Room APIs
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/rooms` | Host a new game room | Yes |
| `GET` | `/api/rooms` | List all open waiting rooms | Yes |
| `GET` | `/api/rooms/{code}` | Get room details & players | Yes |
| `POST` | `/api/rooms/{code}/join` | Join room by 6-char code | Yes |
| `POST` | `/api/rooms/{code}/leave` | Leave room (auto-promotes host) | Yes |
| `POST` | `/api/rooms/{code}/start` | Start game (host only) | Yes |

### Game & Leaderboard APIs
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/games/{code}` | Get current tailored game state | Yes |
| `POST` | `/api/games/{code}/night/werewolf-vote` | Cast werewolf night kill vote | Yes |
| `POST` | `/api/games/{code}/night/doctor-protect` | Choose player to protect | Yes |
| `POST` | `/api/games/{code}/night/detective-investigate` | Investigate a player | Yes |
| `POST` | `/api/games/{code}/day/vote` | Vote to execute a suspect | Yes |
| `GET` | `/api/leaderboard` | View Hall of Fame standings | Yes |
| `GET` | `/api/leaderboard/recent-matches` | View recent match history | Yes |

### WebSocket STOMP Destinations
| Destination | Type | Description |
| :--- | :--- | :--- |
| `/ws` | Endpoint | STOMP WebSocket handshake endpoint (SockJS enabled) |
| `/topic/game/{code}/phase` | Public Sub | Broadcasts phase transitions (`NIGHT_STARTED`, `DAY_STARTED`, etc.) |
| `/topic/game/{code}/events` | Public Sub | Broadcasts morning body discoveries & vote executions |
| `/topic/game/{code}/chat` | Public Sub | Real-time daytime discussion chat stream |
| `/topic/game/{code}/werewolves` | Private Sub | Secret Werewolf pack coordination & target updates |
| `/user/queue/private` | Private Sub | User-targeted secret role reveals & detective probe results |
| `/app/chat/{code}` | App Send | Send in-game chat messages |
| `/app/game/{code}/action` | App Send | Submit real-time actions (Votes, Shields, Investigations) |

---

## 🚀 Getting Started

### Prerequisites
- **Java 21+** (JDK 21 or higher)
- **Maven 3.9+** (or use included wrapper)
- *(Optional)* **Docker & Docker Compose** for containerized deployment

### Quickstart (Zero-Setup Local Dev with In-Memory H2)
1. **Clone the repository:**
   ```bash
   git clone https://github.com/ronye999901-maker/fisrtgame.git
   cd fisrtgame
   ```
2. **Run the application:**
   ```bash
   mvn spring-boot:run
   ```
3. **Open the game in your browser:**
   Navigate to **`http://localhost:8088`**
4. Open multiple browser tabs (or incognito windows) to play a live multiplayer game with yourself or friends!

---

## 🐳 Docker Production Deployment (Spring Boot + PostgreSQL 16)

1. **Start the complete stack with Docker Compose:**
   ```bash
   docker compose up --build -d
   ```
2. Both the Spring Boot application and PostgreSQL container will initialize with automated health checks.
3. Access the live game at `http://localhost:8088`.

---

## 🧪 Testing

The repository includes a comprehensive JUnit 5 test suite covering Security, JWT token life cycles, Room capacities, Game Engine state machine, Role abilities, and WebSocket event routing:

```bash
mvn clean test
```

**Test Summary (25 Tests Passing):**
- `AuthControllerTest` — Registration, login, duplicate detection, bad credentials, protected routes.
- `GameControllerSecurityTest` — Participant-only game state access and host-only manual phase advancement.
- `GameEngineServiceTest` — Role distribution, Doctor protection shields, Detective probe reports, Day voting, Win condition calculations, duplicate-start guard.
- `GameEventPublisherTest` — Public topic broadcasting and private user queue routing.
- `HealthControllerTest` — Liveness and status check.
- `JwtServiceTest` — Token creation, signature verification, claim extraction.
- `LeaderboardControllerTest` — Real per-player match aggregation, win rate computation, and standings ranking.
- `RoomControllerTest` — Room creation, joining, capacity limits, host promotions, start permissions.
- `WebSocketAuthInterceptorTest` — STOMP JWT authentication on `CONNECT` and room/werewolf channel authorization on `SUBSCRIBE`.

---

## 📜 License
This project is open-source and available under the **MIT License**.
