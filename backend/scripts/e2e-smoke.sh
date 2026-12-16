#!/bin/bash
# Smoke test E2E qua api-gateway: dang ky, dang nhap, chong gia mao header, IDOR vi/giao dich, so du.
# Chay sau khi: docker compose up -d (doi cac service dang ky Eureka xong). Can curl va python3.
B=http://localhost:8080/api/v1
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
r=$(req -X DELETE $B/transactions/$TX -H "Authorization: Bearer $T_a"); echo "A delete tx -> $(echo "$r"|tail -1)"
sleep 2
r=$(req $B/wallets/$W -H "Authorization: Bearer $T_a"); echo "A wallet after delete -> balance=$(echo "$r"|head -1|j balance) (expect 5000000)"
r=$(req $B/dashboard/summary -H "Authorization: Bearer $T_a"); echo "A dashboard -> $(echo "$r"|tail -1)"
r=$(req $B/budgets -H "Authorization: Bearer $T_a"); echo "A budgets -> $(echo "$r"|tail -1)"
