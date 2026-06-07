# ARSU – Adaptive Real-Time Streaming Utility

## Overview

ARSU is a scalable adaptive video streaming platform designed to deliver seamless video playback under varying network conditions. The system leverages Adaptive HTTP Live Streaming (HLS) to dynamically adjust video quality in real time, ensuring a smooth viewing experience while minimizing buffering and latency.

Built using Spring Boot, RabbitMQ, Apache Kafka, Redis, and FFmpeg, ARSU follows an event-driven architecture that enables efficient stream processing, asynchronous communication, and high-performance content delivery.

---

## Features

* Adaptive HLS video streaming
* Real-time bitrate adjustment
* Event-driven microservice architecture
* Asynchronous message processing using RabbitMQ
* High-throughput stream processing with Apache Kafka
* Redis-based caching for faster content delivery
* Fault-tolerant and scalable system design
* Low-latency video playback
* Efficient video transcoding and segmentation using FFmpeg

---

## Tech Stack

### Backend

* Java
* Spring Boot
* Spring Web
* Spring Data JPA

### Messaging & Streaming

* RabbitMQ
* Apache Kafka

### Caching

* Redis

### Video Processing

* FFmpeg
* HLS (HTTP Live Streaming)

### Database

* PostgreSQL

### Tools & DevOps

* Docker
* Git
* GitHub

---

## Architecture

```mermaid
flowchart TD
    A[Video Upload / Source] --> B[Spring Boot Service]
    B --> C[RabbitMQ]
    C --> D[Kafka Stream Processing]
    D --> E[FFmpeg Transcoding]
    E --> F[HLS Segment Generation]
    B --> G[Redis Cache]
    F --> H[Video Storage]
    H --> I[CDN / Streaming Server]
    I --> J[End Users]
```

---

## How It Works

1. Video content is uploaded to the platform.
2. Spring Boot services manage incoming requests and streaming workflows.
3. RabbitMQ handles asynchronous communication between services.
4. Kafka processes streaming events and manages real-time data flow.
5. FFmpeg transcodes videos into multiple resolutions and generates HLS segments.
6. Redis caches frequently accessed data to reduce latency.
7. HLS playlists and segments are served to users.
8. Clients automatically switch between available bitrates based on network conditions.

---

## Performance Optimizations

* Implemented Redis caching to reduce response times and improve content delivery speed.
* Optimized event processing pipelines using Apache Kafka.
* Reduced backend bottlenecks through asynchronous communication with RabbitMQ.
* Improved streaming reliability through adaptive bitrate selection.
* Designed scalable architecture capable of handling large user traffic.

---

## Project Structure

```text
arsu/
│
├── backend/
│   ├── controllers/
│   ├── services/
│   ├── repositories/
│   └── config/
│
├── streaming/
│   ├── ffmpeg/
│   ├── hls/
│   └── transcoding/
│
├── messaging/
│   ├── kafka/
│   └── rabbitmq/
│
├── cache/
│   └── redis/
│
├── database/
│
└── docs/
```

---

## Future Enhancements

* Live video streaming support
* AI-based bitrate prediction
* Advanced analytics dashboard
* Multi-CDN deployment
* Real-time viewer engagement metrics
* Edge caching integration

---

## Key Learnings

Through this project, I gained hands-on experience with:

* Adaptive video streaming concepts
* Distributed system design
* Event-driven architectures
* Apache Kafka and RabbitMQ integration
* Redis caching strategies
* Video transcoding using FFmpeg
* Scalable backend development with Spring Boot

---

## Author

**Jyoti Sharma**

B.Tech Information Technology | Software Engineering Enthusiast

Passionate about building scalable systems, distributed applications, and real-time platforms.
