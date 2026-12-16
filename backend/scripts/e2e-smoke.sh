#!/bin/bash
# Smoke test E2E qua api-gateway: dang ky, dang nhap, refresh, dang xuat, chong gia mao header,
# IDOR vi/giao dich, danh muc, loi moi gia dinh, so du.
# Chay sau khi: docker compose up -d (doi cac service dang ky Eureka xong). Can curl va python3.
B=${BASE_URL:-http://localhost:8080}/api/v1
j(){ python3 -I -c "import sys,json;d=json.load(sys.stdin);
def f(o,k):
  if isinstance(o,dict):
    if k in o: return o[k]
    for v in o.values():
      r=f(v,k)
      if r is not None: return r
  if isinstance(o,list):
    for v in o:
      r=f(v,k)
      if r is not None: return r
print(f(d,sys.argv[1]))" "$1"; }
req(){ curl -s -m20 -w '\n%{http_code}' "$@"; }
S=$RANDOM
for u in a b; do
  r=$(req -X POST $B/auth/register -H 'Content-Type: application/json' -d "{\"email\":\"$u$S@test.dev\",\"password\":\"Password123!\",\"username\":\"$u$S\",\"fullName\":\"User $u\"}"); echo "register $u -> $(echo "$r"|tail -1)"
  r=$(req -X POST $B/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$u$S@test.dev\",\"password\":\"Password123!\"}"); echo "login $u -> $(echo "$r"|tail -1)"
  eval "T_$u=$(echo "$r"|head -1|j token)"
  eval "R_$u=$(echo "$r"|head -1|j refreshToken)"
done
r=$(req $B/users/me -H "Authorization: Bearer $T_a"); echo "A /users/me -> $(echo "$r"|tail -1) $(echo "$r"|head -1|cut -c1-160)"
IDA=$(echo "$r"|head -1|j id)
r=$(req $B/users/me -H "Authorization: Bearer $T_b"); IDB=$(echo "$r"|head -1|j id); echo "ids A=$IDA B=$IDB"
r=$(req $B/users/me -H "Authorization: Bearer $T_b" -H "X-User-Id: $IDA"); echo "B spoof X-User-Id=A -> $(echo "$r"|tail -1) id=$(echo "$r"|head -1|j id) (expect $IDB)"
echo "no token /wallets -> $(req $B/wallets | tail -1) (expect 401)"
echo "forged token -> $(req $B/wallets -H 'Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJ1c2VySWQiOjEsImVtYWlsIjoieEB4LngifQ.abc' | tail -1) (expect 401)"
r=$(req -X POST $B/wallets -H "Authorization: Bearer $T_a" -H 'Content-Type: application/json' -d '{"name":"Vi A","type":"CASH","currency":"VND","initialBalance":5000000,"icon":"ic"}'); echo "A create wallet -> $(echo "$r"|tail -1)"; W=$(echo "$r"|head -1|j id); echo "wallet=$W"
r=$(req $B/wallets -H "Authorization: Bearer $T_a"); echo "A list wallets -> $(echo "$r"|tail -1) $(echo "$r"|head -1|cut -c1-200)"
CAT=1; echo "category=$CAT"
r=$(req -X POST $B/transactions -H "Authorization: Bearer $T_b" -H 'Content-Type: application/json' -d "{\"walletId\":$W,\"categoryId\":${CAT:-1},\"amount\":100000,\"currency\":\"VND\",\"type\":\"EXPENSE\",\"note\":\"hack\",\"transactionDate\":\"2026-12-07T08:00:00\"}"); echo "B create tx in A wallet -> $(echo "$r"|tail -1) $(echo "$r"|head -1|cut -c1-160) (expect 403/4xx)"
r=$(req -X POST $B/transactions -H "Authorization: Bearer $T_a" -H 'Content-Type: application/json' -d "{\"walletId\":$W,\"categoryId\":${CAT:-1},\"amount\":50000,\"currency\":\"VND\",\"type\":\"EXPENSE\",\"note\":\"an sang\",\"transactionDate\":\"2026-12-07T08:00:00\"}"); echo "A create tx -> $(echo "$r"|tail -1) $(echo "$r"|head -1|cut -c1-200)"
TX=$(echo "$r"|head -1|j id)
sleep 2
r=$(req $B/wallets/$W -H "Authorization: Bearer $T_a"); echo "A wallet after tx -> $(echo "$r"|tail -1) balance=$(echo "$r"|head -1|j balance) (expect 4950000)"
r=$(req $B/wallets/$W -H "Authorization: Bearer $T_b"); echo "B read A wallet -> $(echo "$r"|tail -1) (expect 403/404)"
r=$(req "$B/transactions?page=0&size=10" -H "Authorization: Bearer $T_a"); echo "A list tx -> $(echo "$r"|tail -1) $(echo "$r"|head -1|cut -c1-160)"
r=$(req $B/transactions/$TX -H "Authorization: Bearer $T_b"); echo "B read A tx -> $(echo "$r"|tail -1) (expect 4xx)"
r=$(req -X PUT $B/transactions/$TX -H "Authorization: Bearer $T_a" -H 'Content-Type: application/json' -d '{"amount":80000.50}'); echo "A update tx -> $(echo "$r"|tail -1)"
r=$(req $B/wallets/$W -H "Authorization: Bearer $T_a"); echo "A wallet after update -> balance=$(echo "$r"|head -1|j balance) (expect 4919999.5)"
r=$(req -X PUT $B/transactions/$TX -H "Authorization: Bearer $T_a" -H 'Content-Type: application/json' -d '{"amount":9000000}'); echo "A update tx over balance -> $(echo "$r"|tail -1) (expect 422)"
r=$(req -X DELETE $B/transactions/$TX -H "Authorization: Bearer $T_a"); echo "A delete tx -> $(echo "$r"|tail -1)"
sleep 2
r=$(req $B/wallets/$W -H "Authorization: Bearer $T_a"); echo "A wallet after delete -> balance=$(echo "$r"|head -1|j balance) (expect 5000000)"
r=$(req $B/dashboard -H "Authorization: Bearer $T_a"); echo "A dashboard -> $(echo "$r"|tail -1)"
r=$(req $B/budgets -H "Authorization: Bearer $T_a"); echo "A budgets -> $(echo "$r"|tail -1)"

J='Content-Type: application/json'; AA="Authorization: Bearer $T_a"; AB="Authorization: Bearer $T_b"
# Danh muc
SYS=$(curl -s -m20 $B/categories -H "$AA" | python3 -I -c "import sys,json;print(next((c['id'] for c in json.load(sys.stdin)['data'] if c.get('userId') is None),''))")
[ -z "$SYS" ] && echo "(DB chua co danh muc he thong, bo qua buoc xoa)" || echo "A delete system category -> $(req -X DELETE $B/categories/$SYS -H "$AA" | tail -1) (expect 403)"
r=$(req -X POST $B/categories -H "$AA" -H "$J" -d '{"name":"Nuoi meo","type":"EXPENSE"}'); C=$(echo "$r"|head -1|j id); echo "A create category -> $(echo "$r"|tail -1)"
echo "B delete A category -> $(req -X DELETE $B/categories/$C -H "$AB" | tail -1) (expect 404)"
echo "A delete own category -> $(req -X DELETE $B/categories/$C -H "$AA" | tail -1) (expect 200)"
# Loi moi gia dinh: A tu moi email nguoi thu ba, B khong duoc thay hay nhan
r=$(req -X POST $B/families -H "$AA" -H "$J" -d '{"name":"Nha A"}'); F=$(echo "$r"|head -1|j id); echo "A create family -> $(echo "$r"|tail -1)"
echo "A invite B -> $(req -X POST $B/families/$F/invite -H "$AA" -H "$J" -d "{\"email\":\"b$S@test.dev\",\"role\":\"MEMBER\"}" | tail -1)"
echo "A read B invitations -> $(curl -s -m20 "$B/families/invitations?email=b$S@test.dev" -H "$AA" | cut -c1-120) (expect data rong)"
r=$(req $B/families/invitations -H "$AB"); I=$(echo "$r"|head -1|j id); echo "B invitations -> $(echo "$r"|tail -1) id=$I"
echo "A accept B invitation -> $(req -X POST "$B/families/invitations/$I/accept?email=b$S@test.dev" -H "$AA" | tail -1) (expect 404)"
echo "B accept -> $(req -X POST $B/families/invitations/$I/accept -H "$AB" | tail -1) (expect 200)"
# Khong de lo email
echo "find-by-email from outside -> $(req "$B/users/find-by-email?email=b$S@test.dev" -H "$AA" | tail -1) (expect 403)"
echo "share wallet by email -> $(req -X POST $B/wallets/$W/share -H "$AA" -H "$J" -d "{\"email\":\"b$S@test.dev\",\"permissionLevel\":\"READ_ONLY\"}" | tail -1)"
# Refresh va dang xuat
r=$(req -X POST $B/auth/refresh -H "$J" -d "{\"refreshToken\":\"$R_b\"}"); N=$(echo "$r"|head -1|j refreshToken); echo "B refresh -> $(echo "$r"|tail -1) (expect 200)"
echo "B reuse old refresh token -> $(req -X POST $B/auth/refresh -H "$J" -d "{\"refreshToken\":\"$R_b\"}" | tail -1) (expect 401)"
echo "B new refresh token after reuse -> $(req -X POST $B/auth/refresh -H "$J" -d "{\"refreshToken\":\"$N\"}" | tail -1) (expect 401)"
echo "A logout -> $(req -X POST $B/auth/logout -H "$AA" | tail -1) (expect 200)"
echo "A old access token -> $(req $B/wallets -H "$AA" | tail -1) (expect 401)"
echo "A old refresh token -> $(req -X POST $B/auth/refresh -H "$J" -d "{\"refreshToken\":\"$R_a\"}" | tail -1) (expect 401)"
