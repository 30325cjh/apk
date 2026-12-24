-- Gemini x GameGuardian bridge
-- Exported by GG Gemini Companion. Keep this file in GameGuardian's script folder.
local BASE = 'http://127.0.0.1:18787'
local TOKEN = '__BRIDGE_TOKEN__'
local HEADERS = { ['X-GG-Bridge-Key'] = TOKEN }

local TYPES = {
  AUTO = gg.TYPE_AUTO,
  DWORD = gg.TYPE_DWORD,
  QWORD = gg.TYPE_QWORD,
  FLOAT = gg.TYPE_FLOAT,
  DOUBLE = gg.TYPE_DOUBLE,
  WORD = gg.TYPE_WORD,
  BYTE = gg.TYPE_BYTE
}

local function request(path, data)
  local ok, result = pcall(function()
    return gg.makeRequest(BASE .. path, HEADERS, data)
  end)
  if not ok or type(result) ~= 'table' then return nil end
  return result.content
end

local function postResult(count, samples)
  local body = 'RESULT\t' .. tostring(count) .. '\t' .. table.concat(samples, ',')
  request('/result', body)
end

local function runSearch(value, dataType, mode)
  local flag = TYPES[dataType] or gg.TYPE_AUTO
  if mode == 'REFINE' then
    if gg.getResultsCount() == 0 then
      gg.alert('좁힐 검색 결과가 없어. 먼저 새 검색을 해 줘.')
      postResult(0, {})
      return
    end
    gg.refineNumber(value, flag, false, gg.SIGN_EQUAL, 0, -1, 0)
  else
    gg.clearResults()
    gg.searchNumber(value, flag, false, gg.SIGN_EQUAL, 0, -1, 0)
  end

  local count = gg.getResultsCount()
  local sampleRows = gg.getResults(math.min(count, 8))
  local samples = {}
  for i, row in ipairs(sampleRows) do
    samples[#samples + 1] = tostring(row.value)
  end
  postResult(count, samples)
  gg.toast('Gemini 검색 완료: ' .. tostring(count) .. '개')
  gg.setVisible(true)
end

local target = gg.getTargetPackage()
if target == nil then
  gg.alert('먼저 GameGuardian에서 검색할 게임 프로세스를 선택해 줘.')
  return
end

gg.toast('Gemini 연결 스크립트 실행 중')
gg.showUiButton()
local lastErrorAt = 0

while true do
  if gg.isClickedUiButton() then
    gg.setVisible(true)
  end

  local currentTarget = gg.getTargetPackage()
  if currentTarget == nil then
    break
  end
  target = currentTarget

  local command = request('/next')
  if command and command ~= '' and command ~= 'NONE' then
    if command == 'STOP' then
      break
    end
    local value, dataType, mode = command:match('^SEARCH\t([^\t]+)\t([^\t]+)\t([^\t]+)')
    if value and value:match('^[-+]?[%d%.]+$') and TYPES[dataType] then
      local ok, err = pcall(runSearch, value, dataType, mode)
      if not ok then
        request('/result', 'RESULT\tERROR\t' .. tostring(err):gsub('[\r\n\t]', ' '))
        gg.alert('검색 중 오류가 발생했어:\n' .. tostring(err))
      end
    end
  elseif not command then
    if os.time() - lastErrorAt > 10 then
      lastErrorAt = os.time()
      gg.toast('Gemini 앱의 로컬 연결을 확인해 줘.')
    end
  end
  gg.sleep(800)
end

gg.hideUiButton()
gg.toast('Gemini 연결 스크립트 종료')
request('/result', 'STOPPED')
