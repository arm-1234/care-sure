# CareSure Health Insurance

A Health Insurance System built with **Spring Boot** (Java 21) and **gRPC**.

## Structure
- **caresure-protos**: Protocol Buffer definitions (API Contract).
- **caresure-backend**: Spring Boot application.

## Quick Start
```bash
make build

make run
```
Server runs on:
- **REST**: `http://localhost:8080`
- **gRPC**: `localhost:9090`
- **DB**: `http://localhost:8080/h2-console`

## Commands
- `make build` - Build all modules
- `make run` - Start server
- `make proto` - Re-compile protos

## APIs
**REST (8080)**
- `POST /api/v1/policies`
- `POST /api/v1/claims`
- `GET  /api/v1/providers`

**gRPC (9090)**
- `v1.service.ClaimService/SubmitClaim`