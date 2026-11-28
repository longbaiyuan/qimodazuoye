#!/usr/bin/env bash
# 部署后一键验证：健康检查 / 登录 / 纳税人列表 / 申报列表
# 用法：bash scripts/verify.sh [BASE_URL]   默认 http://127.0.0.1:8080/qimo
set -u
BASE="${1:-http://127.0.0.1:8080/qimo}"
USERNAME="${2:-admin}"
PASSWORD="${3:-admin123}"

echo "== 1) 健康检查 =="
curl -fsS "$BASE/health.jsp" || { echo "FAIL health.jsp"; exit 1; }
echo

echo "== 2) 登录 =="
LOGIN=$(curl -fsS -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"username\":\"$USERNAME\",\"password\":\"$PASSWORD\"}") || { echo "FAIL login"; exit 1; }
echo "$LOGIN" | head -c 200; echo
TOKEN=$(printf '%s' "$LOGIN" | python -c "import sys,json; print(json.load(sys.stdin).get('token',''))" 2>/dev/null)
[ -n "$TOKEN" ] || { echo "FAIL token not found"; exit 1; }

echo "== 3) 纳税人列表（带 Token）=="
curl -fsS -H "Authorization: Bearer $TOKEN" "$BASE/api/taxpayers?page=1&size=5" | head -c 300; echo

echo "== 4) 申报列表（带 Token）=="
curl -fsS -H "Authorization: Bearer $TOKEN" "$BASE/api/declarations?page=1&size=5" | head -c 300; echo

echo "== 5) 业务规则：负数计税金额应被拒绝 =="
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST "$BASE/api/declarations" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"taxpayerId":1,"taxTypeId":1,"periodStart":"2026-01-01","periodEnd":"2026-01-31","taxableAmount":-1}'
echo "ALL CHECKS DONE"
