#!/usr/bin/env bash
set -euo pipefail

# Simple helper to run the backend locally using the dev profile (H2 + mock AI).
# Requirements:
# - Java 17
# - Maven 3.9+
#
# Usage:
#   ./run-local.sh
#
# To override the port:
#   SERVER_PORT=9090 ./run-local.sh
#
# To use a real Gemini key (optional — mock is enabled by default in dev):
#   GEMINI_API_KEY=your_key_here ./run-local.sh
#
# To disable mock AI and call the real API:
#   AI_MOCK_ENABLED=false GEMINI_API_KEY=your_key_here ./run-local.sh

cd "$(dirname "$0")"

export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"
export SERVER_PORT="${SERVER_PORT:-8080}"
export AI_MOCK_ENABLED="${AI_MOCK_ENABLED:-true}"

# Pass-through overrides to Spring
MAVEN_ARGS=(-Dspring-boot.run.arguments=--server.port="${SERVER_PORT}",--ai.mock.enabled="${AI_MOCK_ENABLED}")

echo "Starting backend on port ${SERVER_PORT} (profile=${SPRING_PROFILES_ACTIVE}, ai.mock.enabled=${AI_MOCK_ENABLED}) ..."
echo "Tip: curl -s http://localhost:${SERVER_PORT}/api/health | jq"

mvn -q -DskipTests spring-boot:run "${MAVEN_ARGS[@]}"
