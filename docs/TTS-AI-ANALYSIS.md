# TTS and AI — P++ Review and Direction

Status: design analysis plus bundled local-AI/TTS helper examples (`/fuzzip/localai`, `/fuzzip/examples/localai.lua`, `/fuzzip/examples/tts.lua`). No new TTS/AI blocks or TTS helper are ported; ComputerCraft 3.5 already ships `cc.audio.tts` and optional FuzziTTS supplies offline synthesis.

## What P++ did

### Speaker block and turtle

P++ added a speaker block and a matching turtle upgrade. The peripheral exposed two
methods:

- `speak(text, range?, language?, wait?)`
- `synthesize(text, range?, voice?, pitch?, pitchRange?, pitchShift?, rate?, volume?, wait?)`

`speak` used a vendored Google Translate TTS wrapper, sent an audio packet to nearby
clients, and had each client download/play the audio through Java sound. `synthesize`
used the bundled FreeTTS library on the client, exposing Kevin16-style voice parameters.
Completion was reported through `speechComplete` and `synthComplete` events.

The range value only controlled which clients received the packet; it was not true
Minecraft positional audio. The client played the result locally.

### AI Chat Box

The AI Chat Box used `chatterbotapi`/Cleverbot sessions:

- `newSession()`
- `getSession(uuid)`
- `getAllSessions()`
- Session methods: `think(message)`, `thinkAsync(message)`, `getUUID()`, `remove()`
- `ai_response` events

Requests ran on background threads and could suspend `think()` until a matching event.
Sessions were in-memory and were not robustly persisted.

## Problems with the P++ implementation

- The Google Translate TTS endpoint is retired and unauthenticated; `speak` usually
  fails.
- Every Google request had no timeout.
- FreeTTS is old, robotic and runs on the client JVM rather than through Minecraft's
  audio system.
- Audio was not spatialized and used the client's local Java sound path.
- TTS failures did not always produce a completion event, so `wait=true` could hang.
- The AI Chat Box depends on a third-party Cleverbot service, with no self-hosted
  provider, privacy policy, timeout or content controls.
- No shared rate limiting, queueing, maximum text, cancellation or persistent session
  storage.
- The P++ speaker block duplicates ComputerCraft's native speaker peripheral in modern
  CC versions.

## FuzziTTS assessment

`MrFuzzihead/FuzziTTS` is the better TTS foundation:

- Piper neural TTS, fully offline and self-hosted.
- Node/Express HTTP service with `/say` and `/healthz`.
- `ffmpeg` resamples to 48 kHz mono and emits DFPWM, `pcm_u8` or `pcm_s8`.
- The Lua client (`cc/tts.lua`) streams through the native CC speaker with
  `cc.audio.dfpwm` and handles speaker backpressure.
- Docker Compose and voice-model setup are documented.
- MIT license; voice models have their own licenses.

It avoids every major P++ TTS failure: no retired endpoint, no client Java audio, no
third-party TTS service, and the output is already in the format a CC speaker accepts.

Current FuzziTTS concerns to fix before making it an official companion:

- `server.js` keeps one warmed Piper process but calls `piperInstance.stdin.end()` after
  a request. That ends the persistent process; later requests are likely to fail. Either
  serialize requests through a reusable worker protocol or spawn a bounded per-request
  process.
- The `voice`/`lang` selection currently resolves a model for sample-rate purposes, but
  the warmed Piper process is still the default English voice. Non-default voices need
  either separate warm processes or per-request model selection.
- Concurrent requests are not queued; they can write to the same Piper stdin.
- `MAX_TEXT` currently truncates text. Prefer a clear 413/400 response or an explicit
  server-side limit response.
- Add per-client/rate limits, request timeouts and structured error responses.
- Document CC `http_whitelist` clearly and offer a localhost-only default.

The CC Lua side is sound: DFPWM is the right wire format, the speaker-native path avoids
custom audio playback, and it remains usable from ordinary Lua without a new block.

## Bundled Lua helper

Two optional Lua helpers are now mounted under `/fuzzip`. They do not add a new
block, peripheral, or runtime mod dependency.

### TTS: use ComputerCraft's built-in module

No FuzziPeripherals TTS helper is needed. ComputerCraft 3.5 already ships
`cc.audio.tts`:

- It supports the same `/say` contract used by FuzziTTS.
- It supports `dfpwm`, `pcm_u8` and `pcm_s8`.
- It handles `speaker.playAudio` backpressure.
- It includes a test tone and request URL helpers.

Use:

```lua
local tts = require("cc.audio.tts")
tts.endpoint = "http://localhost:8080/say"
tts.speak(peripheral.find("speaker"), "Hello", { format = "dfpwm" })
```

FuzziTTS remains the recommended external service. The only TTS work left is
fixing the FuzziTTS server process/voice/queue issues, not adding a mod helper.

### `/fuzzip/localai`

- OpenAI-compatible chat by default
- Ollama native `/api/chat` via `provider = "ollama"`
- `localai.ask(prompt, opts)`
- `localai.new({ system = ..., max_history = ... })` with `ask`, `reset`,
  `history`
- `localai.models(opts)` for local model discovery
- Optional API key and extra headers, never a shipped key
- No external provider is assumed or selected by default

This is deliberately a bundled Lua helper, not an in-game AI block. It is enough to
validate local Ollama/OpenAI-compatible servers before deciding whether a block
adds value beyond configuration and session ergonomics.

## Recommended direction

### TTS

Do not port the P++ speaker block or FreeTTS path. Use the native CC speaker and
ComputerCraft's built-in `cc.audio.tts` module:

- Make FuzziTTS the official optional companion.
- Document `cc.audio.tts` plus the FuzziTTS `/say` endpoint.
- Keep the service external and optional; no runtime mod dependency.
- Do not add a duplicate `/fuzzip/tts` helper.
- Fix the FuzziTTS process/voice/queue issues before advertising it as a stable bridge.

### AI

Do not port Cleverbot. If AI is added:

- Use an optional **self-hosted OpenAI-compatible endpoint** (Ollama, llama.cpp,
  LocalAI or equivalent), configured by the pack owner.
- Default to disabled; no external service and no shipped API keys.
- Keep the P++ session shape if useful: `newSession`, `getSession`, `getAllSessions`,
  `think`, `thinkAsync`, `remove`, `ai_response`.
- Persist sessions deliberately; add timeouts, cancellation, retry policy, max message
  size, rate limits and clear errors.
- Add privacy/opt-in documentation because prompts leave the game.
- Prefer a Lua HTTP library or a single optional block over a new AI block family. A
  block is justified only if it owns provider configuration, secrets, session storage
  and permissions.

FuzziTTS is TTS-only; it is not an AI backend.

## Suggested order

1. Fix/validate FuzziTTS as a standalone TTS bridge.
2. Ship its Lua client/examples with FuzziPeripherals docs.
3. Decide whether TTS needs any in-game helper beyond the native speaker + Lua library.
4. Design AI separately around a self-hosted provider; do not couple it to FuzziTTS.
