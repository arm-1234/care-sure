# Java 21 configuration
export JAVA_HOME := /opt/homebrew/opt/openjdk@21
export PATH := $(JAVA_HOME)/bin:$(PATH)

.PHONY: build clean run compile proto

# Build Commands
build:
	@echo "📦 Building entire project (Protos + Backend)..."
	./mvnw clean install -DskipTests

compile:
	@echo "🔨 Compiling source code..."
	./mvnw compile

clean:
	@echo "🧹 Cleaning build artifacts..."
	./mvnw clean

run:
	@echo "🚀 Starting CareSure Backend..."
	@echo "   REST API: http://localhost:8080"
	@echo "   gRPC:     localhost:9090"
	@echo "   H2 Console: http://localhost:8080/h2-console"
	@echo ""
	./mvnw -pl caresure-backend spring-boot:run


# Test Commands

test-backend:
	@echo "🧪 Running Backend unit tests..."
	./mvnw -pl caresure-backend test

test-coverage:
	@echo "📊 Running tests with coverage..."
	./mvnw test jacoco:report
	@echo "Coverage report: caresure-backend/target/site/jacoco/index.html"

# Proto Commands
proto:
	@echo "📝 compiling Protocol Buffers..."
	./mvnw -pl caresure-protos clean install
	@echo "✅ Protos compiled and installed"

# Database Commands
h2-console:
	@echo "🗄️  Opening H2 Console..."
	@echo "   URL: http://localhost:8080/h2-console"
	@echo "   JDBC URL: jdbc:h2:mem:caresure"
	@echo "   Username: sa"
	@echo "   Password: (empty)"
	@open http://localhost:8080/h2-console 2>/dev/null || echo "Open manually: http://localhost:8080/h2-console"

