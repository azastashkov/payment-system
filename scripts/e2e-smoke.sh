#!/usr/bin/env bash
# End-to-end smoke test against a running docker-compose stack.
# Usage: ./scripts/e2e-smoke.sh
set -euo pipefail

API="http://localhost:8080"
KEYCLOAK="http://localhost:8081"
REALM="payments"

echo "=== 1. Obtain JWT via client_credentials ==="
TOKEN=$(curl --noproxy '*' -sf -X POST "${KEYCLOAK}/realms/${REALM}/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials&client_id=payments-client&client_secret=payments-secret" \
  | python3 -c 'import json,sys;print(json.loads(sys.stdin.read())["access_token"])')
echo "Got token (length=${#TOKEN})"

echo "=== 2. Submit pay-in ==="
PAYMENT_ID=$(curl --noproxy '*' -sf -X POST "${API}/api/v1/payments" \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(uuidgen)" \
  -d '{
    "buyerId": "11111111-1111-1111-1111-111111111111",
    "sellerId": "22222222-2222-2222-2222-222222222222",
    "amount": 1000.00,
    "currency": "USD",
    "type": "PAY_IN"
  }' | python3 -c 'import json,sys;print(json.loads(sys.stdin.read())["paymentId"])')
echo "Created paymentId=${PAYMENT_ID}"

echo "=== 3. Poll until terminal ==="
for i in $(seq 1 30); do
  STATE=$(curl --noproxy '*' -sf "${API}/api/v1/payments/${PAYMENT_ID}" \
    -H "Authorization: Bearer ${TOKEN}" \
    | python3 -c 'import json,sys;print(json.loads(sys.stdin.read())["state"])')
  echo "  [$i] state=${STATE}"
  case "${STATE}" in
    COMPLETED|FAILED|REFUNDED|CANCELED|PARTIALLY_COMPLETED) break ;;
  esac
  sleep 1
done

echo "=== 4. Inspect events ==="
curl --noproxy '*' -sf "${API}/api/v1/payments/${PAYMENT_ID}/events" -H "Authorization: Bearer ${TOKEN}" | python3 -m json.tool

echo "=== 5. Wallet balance ==="
curl --noproxy '*' -sf "${API}/api/v1/wallets/22222222-2222-2222-2222-222222222222?currency=USD" \
  -H "Authorization: Bearer ${TOKEN}" | python3 -m json.tool || echo "(no wallet yet)"

echo "=== 6. Ledger entries ==="
curl --noproxy '*' -sf "${API}/api/v1/ledger/entries?paymentId=${PAYMENT_ID}" \
  -H "Authorization: Bearer ${TOKEN}" | python3 -m json.tool

echo "=== Smoke test complete ==="
