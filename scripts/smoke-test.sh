#!/usr/bin/env bash
# PawSit 后端冒烟测试：宠物主人 -> 服务人员 -> 管理员 全链路
# 依赖：curl、python（仅用于解析 JSON）
# 用法：bash scripts/smoke-test.sh [BASE_URL]

BASE="${1:-http://127.0.0.1:8080}"
OUT_DIR="${OUT_DIR:-D:/test/pawsit-smoke}"
mkdir -p "$OUT_DIR"
PASS=0
FAIL=0

jget() {
  python -c '
import sys, json
d = json.load(sys.stdin)
for k in sys.argv[1].split("."):
    d = d[int(k)] if k.isdigit() else d[k]
print(d)
' "$1"
}

check() {
  local name="$1" expected="$2" actual="$3"
  if [ "$expected" = "$actual" ]; then
    echo "  [PASS] $name ($actual)"
    PASS=$((PASS + 1))
  else
    echo "  [FAIL] $name expected=$expected actual=$actual"
    FAIL=$((FAIL + 1))
  fi
}

api() {
  local method="$1" path="$2" token="$3" body="$4"
  if [ -n "$body" ]; then
    curl -s -X "$method" "$BASE$path" -H "Content-Type: application/json" \
      ${token:+-H "Authorization: Bearer $token"} -d "$body"
  else
    curl -s -X "$method" "$BASE$path" ${token:+-H "Authorization: Bearer $token"}
  fi
}

echo "== 1. 登录三个角色 =="
TOKEN_O=$(api POST /api/auth/login "" '{"account":"13800000002","password":"123456"}' | jget data.token)
TOKEN_P=$(api POST /api/auth/login "" '{"account":"sitter1@pawsit.cn","password":"123456"}' | jget data.token)
TOKEN_A=$(api POST /api/auth/login "" '{"account":"admin@pawsit.cn","password":"123456"}' | jget data.token)
check "owner phone login" "ok" "$([ -n "$TOKEN_O" ] && echo ok)"
check "provider email login" "ok" "$([ -n "$TOKEN_P" ] && echo ok)"
check "admin login" "ok" "$([ -n "$TOKEN_A" ] && echo ok)"

echo "== 2. 公开浏览 =="
CODE=$(api GET /api/public/venues "" "" | jget code)
check "public venues" "200" "$CODE"
CODE=$(api GET "/api/public/services?type=BOARDING" "" "" | jget code)
check "public boarding services" "200" "$CODE"
CODE=$(api GET /api/public/providers "" "" | jget code)
check "public providers" "200" "$CODE"
CODE=$(api GET /api/public/reviews "" "" | jget code)
check "public reviews" "200" "$CODE"

echo "== 3. 主人下单并支付 =="
TODAY=$(date +%F)
END=$(date -d "+2 day" +%F 2>/dev/null || date -v+2d +%F)
QUOTE=$(api POST /api/bookings/quote "$TOKEN_O" "{\"serviceItemId\":1,\"startDate\":\"$TODAY\",\"endDate\":\"$END\"}")
check "quote total" "142.8" "$(echo "$QUOTE" | jget data.totalAmount)"
ORDER=$(api POST /api/bookings "$TOKEN_O" "{\"serviceItemId\":1,\"petId\":1,\"startDate\":\"$TODAY\",\"endDate\":\"$END\",\"remark\":\"smoke test\"}")
BOOKING_ID=$(echo "$ORDER" | jget data.id)
check "booking status" "PENDING_PAYMENT" "$(echo "$ORDER" | jget data.status)"
ORDER=$(api POST "/api/bookings/$BOOKING_ID/pay" "$TOKEN_O" '{"channel":"WECHAT"}')
check "paid status" "PENDING_ACCEPT" "$(echo "$ORDER" | jget data.status)"
check "paid channel" "WECHAT" "$(echo "$ORDER" | jget data.payChannel)"

echo "== 3b. 上门喂养试算 + 取消/退款/拒单分支 =="
TOMORROW=$(date -d "+1 day" +%F 2>/dev/null || date -v+1d +%F)
END2=$(date -d "+2 day" +%F 2>/dev/null || date -v+2d +%F)
Q2=$(api POST /api/bookings/quote "$TOKEN_O" "{\"serviceItemId\":2,\"startDate\":\"$TOMORROW\",\"endDate\":\"$END2\",\"visitsPerDay\":2}")
check "home feeding quote total" "189.0" "$(echo "$Q2" | jget data.totalAmount)"
O2=$(api POST /api/bookings "$TOKEN_O" "{\"serviceItemId\":2,\"petId\":1,\"startDate\":\"$TOMORROW\",\"endDate\":\"$END2\",\"visitsPerDay\":2,\"timeSlot\":\"10:00\"}")
ID2=$(echo "$O2" | jget data.id)
api POST "/api/bookings/$ID2/pay" "$TOKEN_O" '{"channel":"ALIPAY"}' > /dev/null
S=$(api POST "/api/bookings/$ID2/cancel" "$TOKEN_O" '{"reason":"changed plan"}' | jget data.status)
check "paid order cancel -> refunded" "REFUNDED" "$S"
O3=$(api POST /api/bookings "$TOKEN_O" "{\"serviceItemId\":2,\"petId\":2,\"startDate\":\"$TOMORROW\",\"endDate\":\"$END2\",\"visitsPerDay\":1,\"timeSlot\":\"10:30\"}")
ID3=$(echo "$O3" | jget data.id)
S=$(api POST "/api/bookings/$ID3/cancel" "$TOKEN_O" '{}' | jget data.status)
check "unpaid order cancel" "CANCELLED" "$S"
O4=$(api POST /api/bookings "$TOKEN_O" "{\"serviceItemId\":1,\"petId\":1,\"startDate\":\"$TODAY\",\"endDate\":\"$TOMORROW\"}")
ID4=$(echo "$O4" | jget data.id)
api POST "/api/bookings/$ID4/pay" "$TOKEN_O" '{"channel":"MOCK"}' > /dev/null
S=$(api POST "/api/provider/bookings/$ID4/reject" "$TOKEN_P" '{"reason":"schedule conflict"}' | jget data.status)
check "provider reject -> refunded" "REFUNDED" "$S"

echo "== 4. 服务人员接单 -> 签到 -> 记录 -> 完成 =="
ORDER=$(api POST "/api/provider/bookings/$BOOKING_ID/accept" "$TOKEN_P" "")
check "accept" "ACCEPTED" "$(echo "$ORDER" | jget data.status)"
ORDER=$(api POST "/api/provider/bookings/$BOOKING_ID/checkin" "$TOKEN_P" "")
check "checkin" "IN_SERVICE" "$(echo "$ORDER" | jget data.status)"
REC=$(api POST "/api/provider/bookings/$BOOKING_ID/records" "$TOKEN_P" '{"content":"fed 120g, water ok","foodAmount":"120g","water":"ok","petStatus":"happy"}')
check "add record" "120g" "$(echo "$REC" | jget data.foodAmount)"
ORDER=$(api POST "/api/provider/bookings/$BOOKING_ID/complete" "$TOKEN_P" "")
check "complete" "PENDING_CONFIRM" "$(echo "$ORDER" | jget data.status)"

echo "== 5. 主人确认 -> 评价 =="
ORDER=$(api POST "/api/bookings/$BOOKING_ID/confirm" "$TOKEN_O" "")
check "confirm" "COMPLETED" "$(echo "$ORDER" | jget data.status)"
REVIEW=$(api POST "/api/bookings/$BOOKING_ID/review" "$TOKEN_O" '{"rating":5,"content":"great service"}')
check "review rating" "5" "$(echo "$REVIEW" | jget data.rating)"
CODE=$(api POST "/api/bookings/$BOOKING_ID/review" "$TOKEN_O" '{"rating":5,"content":"dup"}' | jget code)
check "duplicate review rejected" "1000" "$CODE"
STATS=$(api GET /api/provider/stats "$TOKEN_P" "")
INC=$(echo "$STATS" | python -c "import sys,json;d=json.load(sys.stdin);print('ok' if float(d['data']['income'])>0 else 'no')")
check "provider stats income > 0" "ok" "$INC"

echo "== 6. 权限与状态机校验 =="
HTTP=$(curl -s -o /dev/null -w "%{http_code}" -X POST "$BASE/api/provider/bookings/$BOOKING_ID/accept" -H "Authorization: Bearer $TOKEN_O")
check "owner cannot accept (403)" "403" "$HTTP"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" "$BASE/api/admin/statistics" -H "Authorization: Bearer $TOKEN_O")
check "owner cannot access admin (403)" "403" "$HTTP"

echo "== 7. 手机模拟注册 + 验证码登录 + 第三方登录 =="
PHONE="137$((RANDOM % 90000000 + 10000000))"
SMS=$(api POST /api/auth/send-code "" "{\"account\":\"$PHONE\",\"scene\":\"REGISTER\"}")
CODE_SMS=$(echo "$SMS" | jget data.debugCode)
REG_PHONE=$(api POST /api/auth/register "" "{\"account\":\"$PHONE\",\"password\":\"123456\",\"code\":\"$CODE_SMS\",\"nickname\":\"smoke_phone\"}")
TOKEN_N=$(echo "$REG_PHONE" | jget data.token)
check "phone register (mock sms)" "OWNER" "$(echo "$REG_PHONE" | jget data.user.role)"
LOGIN_PHONE=$(api POST /api/auth/send-code "" "{\"account\":\"$PHONE\",\"scene\":\"LOGIN\"}")
CODE_PHONE=$(echo "$LOGIN_PHONE" | jget data.debugCode)
PHONE_TOKEN=$(api POST /api/auth/login/code "" "{\"account\":\"$PHONE\",\"code\":\"$CODE_PHONE\"}" | jget data.token)
check "phone code login (mock sms)" "ok" "$([ -n "$PHONE_TOKEN" ] && echo ok)"
WX=$(api POST /api/auth/login/wechat "" '{"code":"smoke-wx-code","nickname":"smoke_wx"}')
check "wechat login" "OWNER" "$(echo "$WX" | jget data.user.role)"
RESET_SMS=$(api POST /api/auth/send-code "" "{\"account\":\"$PHONE\",\"scene\":\"RESET\"}")
RESET_CODE=$(echo "$RESET_SMS" | jget data.debugCode)
CODE=$(api POST /api/auth/reset-password "" "{\"account\":\"$PHONE\",\"code\":\"$RESET_CODE\",\"newPassword\":\"654321\"}" | jget code)
check "reset password" "200" "$CODE"
NEW_LOGIN=$(api POST /api/auth/login "" "{\"account\":\"$PHONE\",\"password\":\"654321\"}")
check "login with reset password" "ok" "$([ -n "$(echo "$NEW_LOGIN" | jget data.token)" ] && echo ok)"

echo "== 8. 管理员统计、用户禁用、订单导出 =="
STATS=$(api GET /api/admin/statistics "$TOKEN_A" "")
check "statistics order count > 0" "ok" "$([ "$(echo "$STATS" | jget data.orderCount)" -gt 0 ] && echo ok)"
NEW_ID=$(api GET "/api/admin/users?keyword=$PHONE" "$TOKEN_A" "" | jget data.records.0.id)
CODE=$(api PUT "/api/admin/users/$NEW_ID/status" "$TOKEN_A" '{"status":0}' | jget code)
check "disable user" "200" "$CODE"
HTTP=$(curl -s -o /dev/null -w "%{http_code}" "$BASE/api/users/me" -H "Authorization: Bearer $TOKEN_N")
check "disabled user token rejected (403)" "403" "$HTTP"
HTTP=$(curl -s -o "$OUT_DIR/orders.xlsx" -w "%{http_code}" "$BASE/api/admin/bookings/export" -H "Authorization: Bearer $TOKEN_A")
SIZE=$(wc -c < "$OUT_DIR/orders.xlsx")
check "export excel http" "200" "$HTTP"
check "export excel not empty" "ok" "$([ "$SIZE" -gt 2000 ] && echo ok)"
FILE_TYPE=$(file -b "$OUT_DIR/orders.xlsx" 2>/dev/null | head -c 40)
echo "  excel: $OUT_DIR/orders.xlsx ($SIZE bytes, $FILE_TYPE)"

echo "== 9. 服务人员注册 -> 审核 -> 发布场所/服务 =="
P_PHONE="136$((RANDOM % 90000000 + 10000000))"
SMS_P=$(api POST /api/auth/send-code "" "{\"account\":\"$P_PHONE\",\"scene\":\"REGISTER\"}")
CODE_P=$(echo "$SMS_P" | jget data.debugCode)
REG_P=$(api POST /api/auth/register "" "{\"account\":\"$P_PHONE\",\"password\":\"123456\",\"code\":\"$CODE_P\",\"nickname\":\"smoke_provider\",\"role\":\"PROVIDER\"}")
TOKEN_P2=$(echo "$REG_P" | jget data.token)
P_UID=$(echo "$REG_P" | jget data.user.id)
check "provider register audit PENDING" "PENDING" "$(echo "$REG_P" | jget data.user.provider.auditStatus)"
api PUT /api/provider/profile "$TOKEN_P2" '{"realName":"Smoke Provider","experienceYears":2,"serviceArea":"Shanghai Pudong"}' > /dev/null
CODE=$(api POST /api/provider/venues "$TOKEN_P2" '{"name":"smoke venue","city":"Shanghai","address":"test road 1","capacity":3}' | jget code)
check "unapproved provider cannot create venue" "1000" "$CODE"
CODE=$(api POST "/api/admin/providers/$P_UID/audit" "$TOKEN_A" '{"action":"APPROVE","remark":"ok"}' | jget code)
check "admin approve provider" "200" "$CODE"
VENUE=$(api POST /api/provider/venues "$TOKEN_P2" '{"name":"smoke venue","city":"Shanghai","address":"test road 1","capacity":3}')
VID=$(echo "$VENUE" | jget data.id)
check "approved provider create venue" "ok" "$([ -n "$VID" ] && echo ok)"
SVC=$(api POST /api/provider/services "$TOKEN_P2" "{\"venueId\":$VID,\"type\":\"BOARDING\",\"name\":\"smoke boarding\",\"price\":50,\"maxPets\":1}")
SID=$(echo "$SVC" | jget data.id)
check "approved provider create service" "ok" "$([ -n "$SID" ] && echo ok)"
CODE=$(api GET "/api/public/services?providerId=$P_UID" "" "" | jget code)
check "new service publicly visible" "200" "$CODE"

echo
echo "RESULT: PASS=$PASS FAIL=$FAIL"
[ "$FAIL" -eq 0 ]
