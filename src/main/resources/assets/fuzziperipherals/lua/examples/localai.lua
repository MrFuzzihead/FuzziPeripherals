-- Ask a local OpenAI-compatible or Ollama model.
--
-- Prerequisites:
--   * a self-hosted model server, e.g. Ollama on localhost:11434
--   * its host allowed in ComputerCraft's HTTP whitelist
--   * a model that accepts chat messages
os.loadAPI("/fuzzip/localai")

local endpoint = settings.get("fuzzip.ai.endpoint") or "http://localhost:11434/v1"
local model = settings.get("fuzzip.ai.model") or "llama3.2"
local provider = settings.get("fuzzip.ai.provider") or "openai"
local apiKey = settings.get("fuzzip.ai.api_key")

localai.configure({
    endpoint = endpoint,
    model = model,
    provider = provider,
    api_key = apiKey,
    system = "You are a concise ComputerCraft assistant. Answer in plain text."
})

local question = table.concat({ ... }, " ")
if question == "" then
    question = "What is a ComputerCraft turtle in one sentence?"
end
print("Asking " .. model .. "...")
local reply, err = localai.ask(question)
if not reply then
    printError("AI request failed: " .. tostring(err))
    return
end
print(reply)
