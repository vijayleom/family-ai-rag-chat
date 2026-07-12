# Family Tree AI Chat

Family Tree AI Chat is a small but practical example of a Retrieval-Augmented Generation (RAG) chat app for a family tree dataset. The app accepts natural-language questions, maps them to SQL against a PostgreSQL database, retrieves structured facts, and then uses an LLM to turn those facts into a grounded, context-aware answer.

This project is designed as a learning example for building chat applications that do not rely only on model memory. Instead, the system retrieves relevant facts from a database and past interactions before generating a response.

![Family Tree AI Chat example](resources/chatexample.png)

## Why this is a RAG example

The app follows a simple RAG pattern:

1. The user asks a question in natural language.
2. The app maps the question to a SQL query against the family tree database.
3. The query result is converted into JSON and passed as structured context.
4. A lightweight vector-memory store retrieves semantically related past interactions.
5. The LLM receives the current database result plus memory context and generates a grounded reply.

That means the model is not answering purely from its own training memory; it is responding using retrieved evidence from the database and prior chat context.

## Architecture

![Architecture Diagram](resources/ArchitectureDiagram.png)

![Flow diagram](resources/architecture-diagram.svg)

### High-level flow

- User prompt -> keyword / SQL mapper
- SQL execution against PostgreSQL
- Result formatting as JSON
- Semantic retrieval from the local vector-memory store
- Response generation with Ollama / LLM
- Assistant answer shown to the user

## Project structure

- [src/main/java/com/example/aichat/App.java](src/main/java/com/example/aichat/App.java) – main chat loop
- [src/main/java/com/example/aichat/DbClient.java](src/main/java/com/example/aichat/DbClient.java) – executes SQL and returns JSON results
- [src/main/java/com/example/aichat/KeywordMapper.java](src/main/java/com/example/aichat/KeywordMapper.java) – maps prompts to SQL templates for family-tree questions
- [src/main/java/com/example/aichat/VectorMemoryStore.java](src/main/java/com/example/aichat/VectorMemoryStore.java) – stores chat history and retrieves semantically relevant memory
- [src/main/java/com/example/aichat/ResponseGenerator.java](src/main/java/com/example/aichat/ResponseGenerator.java) – combines DB context and memory before sending it to the LLM
- [docker-compose.yml](docker-compose.yml) – PostgreSQL container setup
- [docker/init/init.sql](docker/init/init.sql) – sample family tree data

## Prerequisites

- Java 17+
- Maven
- Docker Desktop (for PostgreSQL)
- Optional: Ollama installed locally for LLM-backed responses

## Warning

This is a demo application. The generated SQL is executed directly against the configured database. Only use it with a safe and trusted database.

## 1. Start PostgreSQL with Docker Compose

From the project root, run:

```bash
docker compose up -d
```

This starts the PostgreSQL service defined in [docker-compose.yml](docker-compose.yml) and loads the seed data from [docker/init/init.sql](docker/init/init.sql).

Verify the database is healthy:

```bash
docker compose ps
```

You can stop it later with:

```bash
docker compose down
```

## 2. Build and run the app

```bash
mvn package
java -jar target/aichat-0.1.0.jar
```

Optional environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/postgres
export DB_USER=postgres
export DB_PASSWORD=postgres
```

## 3. macOS setup for Ollama

The app can use a local Ollama server for richer responses. On macOS, the steps used here were:

### Install Ollama

If you have Homebrew installed:

```bash
brew install ollama
```

If Homebrew is not installed, install it first from https://brew.sh.

### Start Ollama

Start the Ollama service in a terminal:

```bash
ollama serve
```

Leave that terminal running in the background while using the app.

### Pull models

Pull a few models to compare behavior:

```bash
ollama pull llama2
ollama pull mistral
ollama pull qwen
```

In testing, Qwen produced more factual responses grounded in the database result set than Llama2 or Mistral, which were more prone to hallucinating.

### Point the app to Ollama

In a separate terminal, export:

```bash
export OLLAMA_URL=http://localhost:11434/v1/chat/completions
export OLLAMA_MODEL=qwen
```

Then run the app again.

## 4. Verify the Ollama endpoint

You can test the endpoint with:

```bash
curl -s -X POST "$OLLAMA_URL" -H "Content-Type: application/json" \
  -d '{"model":"qwen","messages":[{"role":"user","content":"Say hello"}]}'
```

## 5. Example prompts

Try prompts such as:

- "Who are the parents of Vijay Leo?"
- "Show me the spouse details of Anna Manickam"
- "Who are the children of Joseph Pillai?"
- "Tell me about the siblings of Jency Pricilla"

The app will map the prompt to SQL, execute it, and then use the retrieved DB facts and memory context to form a more grounded answer.

## 6. Notes on the current implementation

- The SQL mapping layer is intentionally simple and easy to extend.
- The response generation path is grounded in DB results and retrieved memory.
- The memory store is currently a lightweight local implementation that acts like a simple vector-based memory layer for the demo.
- For production-scale RAG systems, this can be upgraded to a stronger retrieval stack such as pgvector, Elasticsearch, or a dedicated embeddings service.


