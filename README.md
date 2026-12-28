# NOVA — Agentic LLM

NOVA is a small, extensible AI assistant application built around an existing language model. It adds a chat interface, tool calling, session history, persistent per-session memory, a safe calculator, and optional web search.

> NOVA does not train a frontier model or create intelligence from scratch. Its capability depends on the model configured in `.env`. The app supplies the agent orchestration and user experience around that model.

## Features

- Works with Ollama locally or any OpenAI-compatible chat-completions endpoint.
- Agent loop with bounded tool execution.
- Persistent chat history and user-approved memory, stored in SQLite.
- Calculator tool with a restricted expression parser (no arbitrary Python execution).
- Optional Tavily web search.
- Minimal dark chat UI.
- Secrets stay on the server in environment variables; never put API keys in frontend code.

## Quick start (local model)

1. Install Python 3.11+ and [Ollama](https://ollama.com/).
2. Pull a model that supports tool calling. A small starting point is:

   ```bash
   ollama pull qwen3:8b
   ```

3. Create your environment file:

   ```bash
   cp .env.example .env
   ```

4. Install dependencies and start the server:

   ```bash
   python -m venv .venv
   # Windows:
   .venv\Scripts\activate
   # macOS/Linux:
   # source .venv/bin/activate
   pip install -r requirements.txt
   uvicorn app:app --reload
   ```

5. Open http://127.0.0.1:8000.

## Hosted model

Set `OPENAI_BASE_URL`, `OPENAI_API_KEY`, and `MODEL` in `.env` to the endpoint, key, and model name from your provider. The endpoint must support the OpenAI-compatible `/chat/completions` API and tool calling.

Example (use the exact values supplied by your provider):

```dotenv
OPENAI_BASE_URL=https://api.example.com/v1
OPENAI_API_KEY=your_key_here
MODEL=provider-model-name
```

Never commit your real `.env` file or share API keys in chat or source code. Hosted inference may cost money; check the provider's pricing and usage limits before enabling it.

## Optional web search

Set `TAVILY_API_KEY` in `.env` to enable the `web_search` tool. Without it, NOVA still works with the calculator and memory tools.

## Configuration

See `.env.example`. The default database is `nova.sqlite3` in the project directory.

## Current limitations

- This is an agent application, not a newly trained foundation model.
- Model quality, context length, speed, and tool reliability depend on the provider and selected model.
- Memory is scoped to a browser session ID on this installation. It is not encrypted or synced between devices.
- Web search is optional and requires a Tavily key.
- Tool execution is deliberately limited; NOVA cannot run arbitrary shell commands or execute arbitrary code.

## Development

Run the API tests:

```bash
python -m unittest discover -s tests -v
```

Contributions should add tests for new tools and keep secrets out of commits.


## Security note

This starter app has no user authentication or rate limiting. Run it on your own machine only (`127.0.0.1`) unless you add authentication, HTTPS, request limits, and proper secret management first. Do not expose the development server directly to the public internet.
