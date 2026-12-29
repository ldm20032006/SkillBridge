# SkillBridge – AI-Powered Skill Exchange Platform (MVP 1.0)

> **Learn. Teach. Exchange. Grow.**  
> Khung dự án khởi tạo dựa trên tài liệu đặc tả **SRS-SKILLBRIDGE-001 (v1.0 Draft)**.

## Kiến trúc tổng quan

- **Backend**: Modular Monolith (Java 21 / Spring Boot 3.x, Spring Security, Spring Data JPA, PostgreSQL, Flyway, Redis tùy chọn)
- **Frontend**: Web App responsive (React 19, TypeScript, Vite, Tailwind CSS)
- **Infrastructure**: Docker Compose (PostgreSQL 16, Redis 7)

## Cấu trúc thư mục

```text
skillbridge/
├── backend/                     # Spring Boot Modular Monolith
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/skillbridge/
│       │   ├── SkillBridgeApplication.java
│       │   ├── common/          # Config, Security, Exception, Audit, BaseEntity
│       │   ├── integration/     # AI Adapter, Push Adapter, File Storage Adapter
│       │   └── modules/         # 12 Domain Modules theo SRS Mục 10.1
│       │       ├── auth/
│       │       ├── profile/
│       │       ├── skill/
│       │       ├── mentor/
│       │       ├── matching/
│       │       ├── exchange/
│       │       ├── booking/
│       │       ├── chat/
│       │       ├── review/
│       │       ├── dispute/
│       │       ├── notification/
│       │       └── admin/
│       └── resources/
│           ├── application.yml
│           └── db/migration/    # Flyway SQL migrations
├── frontend/                    # React + TypeScript + Vite + Tailwind CSS
│   ├── package.json
│   └── src/
│       ├── app/                 # Router, Providers, Layout
│       ├── features/            # 12 Feature Modules theo SRS Mục 8.1
│       └── shared/              # API client, UI components, types, utils
├── docker-compose.yml
├── .env.example
└── README.md
```

## Khởi chạy nhanh (Local Development)

### 1. Khởi động Database & Redis
```bash
cp .env.example .env
docker compose up -d
```

### 2. Chạy Backend
```bash
cd backend
mvn spring-boot:run
```
(Hoặc dùng `./mvnw` sau khi khởi tạo Maven Wrapper). Health check: `GET http://localhost:8080/api/v1/health`.

### 3. Chạy Frontend
```bash
cd frontend
npm install
npm run dev
```
Truy cập: `http://localhost:5173`.
