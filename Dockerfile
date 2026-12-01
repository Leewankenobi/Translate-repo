# 1. Start from an image that already has Java 21 (Linux inside)
FROM eclipse-temurin:21-jdk

# 2. A variable for the Go version, so it's easy to change in one place
ARG GO_VERSION=1.24.7

# 3. Install the other tools: git, Python, Node (for Claude Code), Go
RUN apt-get update && apt-get install -y --no-install-recommends \
        git python3 curl ca-certificates nodejs npm \
 && curl -fsSL https://go.dev/dl/go${GO_VERSION}.linux-amd64.tar.gz | tar -C /usr/local -xz \
 && npm install -g @anthropic-ai/claude-code \
 && rm -rf /var/lib/apt/lists/*

# 4. Let the shell find Go
ENV PATH=/usr/local/go/bin:$PATH

# 5. The folder we'll work in inside the container
WORKDIR /work
# 6. Let git (and the agent's commits) work on the mounted repo
RUN git config --system --add safe.directory /work
