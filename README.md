# ARSU – Adaptive Real-Time Streaming Utility

ARSU is a high-throughput, enterprise-grade adaptive video streaming platform built with **Spring Boot 3**, **React**, **FFmpeg**, **MongoDB**, **Redis**, **RabbitMQ**, and **Apache Kafka**.

The platform leverages **HTTP Live Streaming (HLS)** to deliver seamless video playback under fluctuating network conditions, dynamically switching bitrates in real time (240p, 480p, 720p, 1080p) to eliminate buffering and provide a broadcast-quality user experience.

---

## 1. System Architecture & Workflow

```mermaid
flowchart TD
    subgraph Client["Client Tier (React + Video.js)"]
        UI["Web Browser / Client UI"]
        Player["Video.js HLS Adaptive Player"]
    end

    subgraph Gateway["Reverse Proxy & Gateway"]
        Nginx["Nginx (Port 3000)"]
    end

    subgraph BackendTier["Application Core (Spring Boot 3.4)"]
        API["Spring Web REST Controllers"]
        Validator["AppStartupValidator (Pre-flight Probes)"]
        Transcoder["FFmpeg Transcoding Engine"]
    end

    subgraph Messaging["Distributed Event Tier"]
        RMQ["RabbitMQ (Task Queue)"]
        Kafka["Apache Kafka (Event Stream)"]
    end

    subgraph Persistence["Storage & State Tier"]
        Mongo[("MongoDB (Video / User / Comment Docs)")]
        Redis[("Redis (Metadata & Cache Store)")]
        Storage[("Local / Mount Volume HLS Storage")]
    end

    UI -->|Upload Video| Nginx
    Nginx -->|/api/* Proxy| API
    API -->|Async Task| RMQ
    RMQ -->|Consume Job| Transcoder
    Transcoder -->|Bitrate Ladder Transcode| Storage
    Transcoder -->|Publish Video Event| Kafka
    API -->|Cache Queries| Redis
    API -->|Persist Metadata| Mongo
    Player -->|Request Master .m3u8| Nginx
    Nginx -->|Serve HLS Segments .ts| Storage
```

### Video Ingestion & Transcoding Pipeline
1. **Video Upload**: Clients upload raw video files via `POST /api/videos/upload`.
2. **Asynchronous Enqueueing**: The upload event is published to **RabbitMQ** for non-blocking worker processing.
3. **Adaptive Bitrate Transcoding**: A background worker leverages **FFmpeg** to transcode the source video into an HLS bitrate ladder:
   - **1080p Full HD** (`1920x1080`, 5000k bitrate)
   - **720p HD** (`1280x720`, 2800k bitrate)
   - **480p SD** (`854x480`, 1400k bitrate)
   - **240p Mobile** (`426x240`, 400k bitrate)
4. **HLS Segmentation**: FFmpeg slices streams into 10-second `.ts` transport stream chunks and generates resolution-specific `.m3u8` playlists alongside a root master index playlist.
5. **Event Streaming**: Completion notifications are emitted to **Apache Kafka** (`example-messages` topic) to notify subscribers.
6. **Adaptive Playback**: The frontend Video.js player monitors client bandwidth in real time and smoothly switches between resolutions without interrupting audio or video playback.

---

## 2. Tech Stack

| Component | Technology | Description |
| :--- | :--- | :--- |
| **Backend Engine** | Java 17, Spring Boot 3.4.1 | High-concurrency RESTful microservice |
| **Database** | MongoDB 6.0 | Document database for video metadata, users, and comments |
| **Caching Layer** | Redis 7.0 | In-memory key-value store for sub-millisecond metadata lookups |
| **Task Queue** | RabbitMQ 3.12 | AMQP message broker for decoupled asynchronous video processing |
| **Event Streaming** | Apache Kafka | Distributed event streaming for video processing lifecycle events |
| **Transcoding Engine** | FFmpeg | Multi-threaded video transcoding and HLS segmentation |
| **Frontend UI** | React 18, Vite | Single-page application with responsive styling |
| **Video Player** | Video.js (`@videojs/http-streaming`) | Production HLS adaptive bitrate video player |
| **Reverse Proxy** | Nginx Alpine | Gateway routing API requests and serving static assets |
| **Containerization** | Docker, Docker Compose | Multi-container orchestration with dependency health checks |

---

## 3. Repository Structure

```text
ARSU-The-Streaming-Application/
├── arsu-frontend/                  # React 18 + Vite Frontend Application
│   ├── src/
│   │   ├── components/             # VideoPlayer, VideoList, UploadVideo, Login, Register
│   │   ├── App.jsx                 # Application layout and routing
│   │   └── main.jsx                # React DOM entrypoint
│   ├── Dockerfile                  # Multi-stage frontend container (Vite -> Nginx)
│   └── nginx.conf                  # Nginx reverse proxy configuration
│
├── backend/
│   └── arsu/                       # Spring Boot 3.4 Application
│       ├── src/main/java/com/example/arsu/
│       │   ├── config/             # Redis, RabbitMQ, Security, FFmpeg, StartupValidator
│       │   ├── controller/         # REST API endpoints (Video, User, Comment)
│       │   ├── model/              # MongoDB Document schemas
│       │   ├── rabbitmq/           # Message queue producers and consumers
│       │   ├── repository/         # Spring Data MongoDB repositories
│       │   └── service/            # Core business logic & FFmpeg execution
│       ├── src/main/resources/     # Application configuration (dev, docker, prod)
│       └── Dockerfile              # Multi-stage JDK 17 build with FFmpeg installed
│
├── Storage/                        # Local persistent volume for HLS segments (.m3u8, .ts)
├── docker-compose.yml              # Complete container stack definition
├── .env.example                    # Environment configuration template
└── .gitignore                      # Comprehensive git exclusion rules
```

---

## 4. Getting Started

### Prerequisites
- [Docker](https://docs.docker.com/get-docker/) & [Docker Compose](https://docs.docker.com/compose/) installed.
- (Optional for local development): Java 17+, Maven 3.8+, Node.js 18+, FFmpeg.

### Quick Start (Docker Compose)
1. **Clone the repository**:
   ```bash
   git clone https://github.com/JyotiBhardwajj/ARSU-The-Streaming-Application.git
   cd ARSU-The-Streaming-Application
   ```

2. **Launch the entire stack**:
   ```bash
   docker-compose up -d --build
   ```

3. **Verify running containers**:
   ```bash
   docker-compose ps
   ```

### Service Access Points
- **Web Frontend**: [http://localhost:3000](http://localhost:3000)
- **Backend REST API**: [http://localhost:8080](http://localhost:8080)
- **RabbitMQ Management**: [http://localhost:15672](http://localhost:15672) (User: `guest` / Pass: `guest`)
- **MongoDB**: `mongodb://localhost:27017/arsu`
- **Redis CLI**: `redis://localhost:6379`
- **Kafka Broker**: `localhost:9092`

---

## 5. API Endpoints Overview

### Video Management
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/videos/upload` | Upload video multipart file and trigger HLS transcoding |
| `GET` | `/api/videos/all` | List all processed videos with metadata |
| `GET` | `/api/videos/{id}` | Retrieve video metadata and HLS master playlist URL |
| `GET` | `/api/videos/{id}/master.m3u8` | Stream adaptive HLS master playlist |
| `GET` | `/api/videos/{id}/{quality}/{segment}.ts` | Fetch individual transport stream segment |

### User & Authentication
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/users/register` | Register new user account |
| `POST` | `/api/users/login` | Authenticate user and issue session token |

### Comments & Interactions
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/comments/add` | Post a comment on a video |
| `GET` | `/api/comments/video/{videoId}` | Retrieve all comments for a video |

---

## 6. Resilience & Production Readiness

- **Pre-flight Startup Validator (`AppStartupValidator`)**: Automatically verifies connectivity to MongoDB, Redis, RabbitMQ, Kafka, and the FFmpeg binary on application boot before serving traffic.
- **Graceful Retries**: Implements exponential backoff retries on distributed broker connections.
- **Reverse Proxy Gateway**: Nginx isolates the Spring Boot backend, routes static assets directly, and proxies API calls seamlessly.

---

## 7. Author

**Jyoti Bhardwaj**
- GitHub: [@JyotiBhardwajj](https://github.com/JyotiBhardwajj)
