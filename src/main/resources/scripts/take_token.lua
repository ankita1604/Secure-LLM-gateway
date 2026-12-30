-- Takes one token from a bucket. Redis runs a script as one step, so two requests arriving together
-- cannot both take the last token.
-- KEYS[1] bucket   ARGV[1] bucket size   ARGV[2] tokens added per minute   ARGV[3] time now in ms
-- Returns 0 if a token was taken, otherwise the wait in ms until there is one.
local size = tonumber(ARGV[1])
local per_ms = tonumber(ARGV[2]) / 60000
local now = tonumber(ARGV[3])

local bucket = redis.call('HMGET', KEYS[1], 'tokens', 'updated_at')
local tokens = tonumber(bucket[1]) or size
local updated_at = tonumber(bucket[2]) or now

tokens = math.min(size, tokens + math.max(0, now - updated_at) * per_ms)

local wait = 0
if tokens >= 1 then
  tokens = tokens - 1
else
  wait = math.ceil((1 - tokens) / per_ms)
end

redis.call('HSET', KEYS[1], 'tokens', tostring(tokens), 'updated_at', tostring(now))
-- By this time the bucket would be full again, so it can be forgotten.
redis.call('PEXPIRE', KEYS[1], math.ceil(size / per_ms))
return wait
