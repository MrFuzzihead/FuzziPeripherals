-- Speak through the nearest ComputerCraft speaker using CC's built-in
-- cc.audio.tts module and a FuzziTTS/Piper endpoint.
--
-- No FuzziPeripherals-specific TTS helper is needed: ComputerCraft 3.5 ships
-- cc.audio.tts, and FuzziTTS implements the same /say contract.
local tts = require("cc.audio.tts")

local endpoint = settings.get("fuzzip.tts.endpoint") or "http://localhost:8080/say"
local speaker = peripheral.find("speaker")
if not speaker then
    printError("No speaker attached")
    return
end

tts.endpoint = endpoint
local text = table.concat({ ... }, " ")
if text == "" then
    text = "FuzziPeripherals TTS is ready"
end
print("Synthesizing: " .. text)
local ok, err = tts.speak(speaker, text, {
    endpoint = endpoint,
    lang = settings.get("fuzzip.tts.lang") or "en",
    voice = settings.get("fuzzip.tts.voice"),
    format = "dfpwm"
})
if not ok then
    printError("TTS failed: " .. tostring(err))
end
