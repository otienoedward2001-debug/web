# Hexan AI Assistant

This repository contains an Enterprise-style AI Assistant built with Java 21 and Spring Boot. The backend will integrate with an LLM provider (OpenAI / Ollama / Anthropic) via LangChain4j or Spring AI.

Quick start

1. Set your LLM provider API key as an environment variable. Example for OpenAI:

```bash
export OPENAI_API_KEY="sk-..."
```

2. Build and run with Maven:

```bash
mvn -U clean package
mvn spring-boot:run
```

3. Open your browser at `http://localhost:8080/` to use the AI assistant UI.

4. Frontend assets are served from `src/main/resources/static/`, including `index.html`.

Next steps
- Phase 2: implement AI client configuration and chat memory provider.
- Phase 3: create chat REST endpoints and optional SSE streaming.
- Phase 4: add a Tailwind CSS chat UI in `src/main/resources/static/`.
