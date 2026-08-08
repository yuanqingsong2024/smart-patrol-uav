# Smart Patrol UAV - Low-Altitude Inspection Platform

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Java Version](https://img.shields.io/badge/Java-17+-orange.svg)](https://adoptium.net/)
[![Node Version](https://img.shields.io/badge/Node.js-20+-green.svg)](https://nodejs.org/)
[![Build Status](https://github.com/yuanqingsong2024/smart-patrol-uav/actions/workflows/ci.yml/badge.svg)](https://github.com/yuanqingsong2024/smart-patrol-uav/actions)

> English | [中文](README.md)

A comprehensive low-altitude inspection platform for the DJI ecosystem. Manage drones, plan patrol routes, execute missions, monitor flights in real-time, and analyze inspection data - all in one integrated system.

---

## 📖 Table of Contents

- [Features](#-features)
- [Architecture](#-architecture)
- [Tech Stack](#-tech-stack)
- [Quick Start](#-quick-start)
- [Documentation](#-documentation)
- [Project Structure](#-project-structure)
- [Development](#-development)
- [Testing](#-testing)
- [Deployment](#-deployment)
- [Contributing](#-contributing)
- [License](#-license)

---

## ✨ Features

### Core Capabilities

| Module | Description |
|--------|-------------|
| **Dashboard** | Real-time overview with KPIs, trends, device statistics, and alerts |
| **Device Management** | Drone fleet, dock/station management, vendor management, device binding |
| **Route Planning** | Route creation, waypoint management, simulation & dry-run |
| **Mission Control** | Plan scheduling, task dispatch, lifecycle management |
| **Live Monitoring** | Real-time video streaming, telemetry data, trajectory tracking |
| **Media Library** | Media storage, preview, upload management via MinIO |
| **Algorithm Management** | AI algorithm instances, templates, and health monitoring |
| **Alert System** | Alert aggregation, processing, and analytics |
| **Reports & Statistics** | Patrol reports, trend analysis, export capabilities |
| **System Management** | Organization, user, role, and permission management |

### Advanced Features

- **WebSocket Real-time Communication** - Live telemetry updates and event notifications
- **DJI Cloud Integration** - Connect with DJI Cloud API via HTTP/MQTT
- **Multi-dock Support** - Manage multiple DJI Docks from a unified interface
- **Docker Deployment** - One-command deployment with Docker Compose

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Frontend (Vue 3)                        │
│   Dashboard │ Devices │ Routes │ Missions │ Media │ System  │
└─────────────────────────────┬───────────────────────────────┘
                              │ REST API / WebSocket
┌─────────────────────────────▼───────────────────────────────┐
│                     Backend (Spring Boot 3)                   │
│  ┌──────────┬──────────┬──────────┬──────────┬──────────┐    │
│  │   Auth   │  Fleet   │  Route   │  Task    │  Media   │    │
│  │ Dashboard│  Dock    │  Plan    │ Telemetry│  Alert   │    │
│  │   MQTT   │  Cloud   │  Live    │   DRC    │  Report  │    │
│  └──────────┴──────────┴──────────┴──────────┴──────────┘    │
└─────────────────────────────┬───────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
        ▼                     ▼                     ▼
┌───────────────┐     ┌───────────────┐     ┌───────────────┐
│  PostgreSQL   │     │     Redis     │     │     Kafka     │
│  (Database)  │     │   (Cache)     │     │   (Events)    │
└───────────────┘     └───────────────┘     └───────────────┘
                                                        │
                                                  ┌──────┴──────┐
                                                  │    MinIO    │
                                                  │  (Storage)  │
                                                  └─────────────┘
```

---

## 🛠️ Tech Stack

### Backend

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 17+ | Runtime |
| Spring Boot | 3.2.5 | Framework |
| MyBatis-Plus | 3.5.5 | ORM |
| Sa-Token | 1.38.0 | Authentication |
| PostgreSQL | 15+ | Database |
| Redis | 7+ | Cache/Session |
| Kafka | 3+ | Event Streaming |
| WebSocket | - | Real-time |
| Eclipse Paho | 1.2.5 | MQTT Client |

### Frontend

| Technology | Version | Purpose |
|------------|---------|---------|
| Vue.js | 3.4.25 | Framework |
| Vue Router | 4.3.2 | Routing |
| Pinia | 2.1.7 | State Management |
| TypeScript | 5.4.5 | Language |
| Vite | 5.2.8 | Build Tool |
| Axios | 1.6.8 | HTTP Client |
| ESLint | 8.57.0 | Linter |

### Infrastructure

| Technology | Purpose |
|------------|---------|
| Docker | Containerization |
| Docker Compose | Orchestration |
| MinIO | Object Storage |
| GitHub Actions | CI/CD |

---

## 🚀 Quick Start

### Prerequisites

- Java 17+
- Node.js 20+
- Docker 24+
- Maven 3.9+

### Option 1: Docker Deployment (Recommended)

```bash
# Clone the repository
git clone https://github.com/yuanqingsong2024/smart-patrol-uav.git
cd smart-patrol-uav

# Start with Mini mode (PostgreSQL + Redis + Backend + Frontend)
npm run ops:run:mini

# Or start with Full mode (includes Kafka + MinIO)
npm run ops:run:full
```

Access the application:
- Frontend: http://localhost:15173
- Backend API: http://localhost:18080
- Health Check: http://localhost:18080/actuator/health
- MinIO Console (full mode): http://localhost:19001

**Default Credentials:**
- Username: `superadmin`
- Password: `admin123`

### Option 2: Local Development

#### Backend

```bash
# Navigate to backend directory
cd backend

# Build the project
mvn clean install

# Run tests
mvn -f pom.xml -pl platform -am test

# Start the application
mvn -f pom.xml -pl platform spring-boot:run
```

#### Frontend

```bash
# Navigate to frontend directory
cd frontend

# Install dependencies
npm ci

# Start development server
npm run dev
```

---

## 📚 Documentation

For detailed documentation, please refer to the [docs/](docs/) directory:

| Document | Description |
|----------|-------------|
| [QUICK_START.md](docs/QUICK_START.md) | Getting started guide |
| [DEPLOY_DOCKER.md](docs/DEPLOY_DOCKER.md) | Docker deployment details |
| [DEVELOPMENT.md](docs/DEVELOPMENT.md) | Development guidelines |
| [DB_SCHEMA.md](docs/DB_SCHEMA.md) | Database schema |
| [FEATURE_DESIGN.md](docs/FEATURE_DESIGN.md) | Feature design docs |
| [SYSTEM_DETAIL.md](docs/SYSTEM_DETAIL.md) | System architecture |
| [API_EXAMPLES.md](docs/API_EXAMPLES.md) | API usage examples |
| [DJI_CLOUD_API_ONBOARDING.md](docs/DJI_CLOUD_API_ONBOARDING.md) | DJI Cloud integration |

---

## 📁 Project Structure

```
smart-patrol-uav/
├── backend/                    # Spring Boot backend
│   ├── pom.xml                 # Maven parent POM
│   └── platform/               # Main business module
│       └── src/
│           ├── main/java/      # Source code
│           └── test/java/      # Unit tests
│
├── frontend/                   # Vue 3 frontend
│   ├── package.json
│   └── src/
│       ├── views/             # Page components
│       ├── components/        # Reusable components
│       ├── router/            # Route definitions
│       ├── services/          # API services
│       ├── stores/            # Pinia stores
│       └── types/             # TypeScript types
│
├── docker/                    # Docker resources
│   └── init/                  # Database init scripts
│
├── docs/                      # Documentation
│
├── scripts/                   # Deployment & smoke test scripts
│
├── docker-compose.yml         # Base compose file
├── docker-compose.mini.yml    # Mini mode (core services only)
├── docker-compose.full.yml    # Full mode (all services)
├── .env.dji.example           # DJI API environment template
│
├── LICENSE                    # Apache 2.0 License
├── NOTICE                     # Third-party notices
├── README.md                  # Chinese README
├── README.en.md               # English README
├── CONTRIBUTING.md            # Contribution guidelines
├── CODE_OF_CONDUCT.md         # Community code of conduct
└── SECURITY.md                # Security policy
```

---

## 🔧 Development

### Environment Variables

Copy the template and configure:

```bash
cp .env.dji.example .env
```

Key environment variables:

| Variable | Description | Required |
|----------|-------------|----------|
| `DJI_APP_ID` | DJI Application ID | For DJI Cloud |
| `DJI_APP_KEY` | DJI Application Key | For DJI Cloud |
| `DJI_APP_SECRET` | DJI Application Secret | For DJI Cloud |
| `DJI_HTTP_BASE_URL` | DJI Cloud API Base URL | For DJI Cloud |

### Code Style

- **Java**: Follow standard Java conventions
- **TypeScript/Vue**: Use ESLint configuration in `frontend/`
- **Commits**: Follow [Conventional Commits](https://www.conventionalcommits.org/)

---

## 🧪 Testing

### Backend Tests

```bash
# Run all tests
mvn -f backend/pom.xml -pl platform -am test

# Run specific test class
mvn -f backend/pom.xml -pl platform -Dtest=TaskServiceTest test
```

### Frontend Lint

```bash
cd frontend
npm run lint
```

### Smoke Tests

```bash
# Run smoke tests
npm run ops:smoke
```

---

## 🚢 Deployment

### Docker Compose Modes

#### Mini Mode
```bash
npm run ops:run:mini
```
Services: PostgreSQL + Redis + Backend + Frontend

#### Full Mode
```bash
npm run ops:run:full
```
Services: PostgreSQL + Redis + Kafka + MinIO + Backend + Frontend

### Ports

| Service | Port |
|---------|------|
| Frontend | 15173 |
| Backend API | 18080 |
| PostgreSQL | 15432 |
| Redis | 16379 |
| Kafka | 19092 |
| MinIO Console | 19001 |

---

## 🤝 Contributing

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

### Development Workflow

1. Fork the repository
2. Create a feature branch (`git checkout -b feat/your-feature`)
3. Commit your changes (`git commit -m 'feat(scope): add new feature'`)
4. Push to the branch (`git push origin feat/your-feature`)
5. Open a Pull Request

### Code of Conduct

Please read our [Code of Conduct](CODE_OF_CONDUCT.md) before contributing.

---

## 🔒 Security

If you discover a security vulnerability, please see [SECURITY.md](SECURITY.md) for reporting instructions.

---

## 📄 License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- [DJI](https://www.dji.com/) - For the DJI Cloud API and drone ecosystem
- [Spring Boot](https://spring.io/projects/spring-boot) - For the excellent Java framework
- [Vue.js](https://vuejs.org/) - For the progressive JavaScript framework
- All contributors and community members

---

## 📬 Contact

- **Issues**: [GitHub Issues](https://github.com/yuanqingsong2024/smart-patrol-uav/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yuanqingsong2024/smart-patrol-uav/discussions)

---

<p align="center">
  <strong>Made with ❤️ by the Smart Patrol UAV Team</strong>
</p>
