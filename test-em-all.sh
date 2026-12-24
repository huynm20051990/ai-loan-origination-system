#!/usr/bin/env bash
# End-to-end smoke test for the AI Loan Origination System running via Docker Compose.
# Usage: ./test-em-all.sh
# Requires: curl, jq, a running docker compose stack (docker compose up -d)
set -euo pipefail
cd "$(dirname "$0")"

trap 'echo -e "\n\033[1;33m→ Stopping Docker Compose...\033[0m"; docker compose down' EXIT

GATEWAY="http://localhost:8081"
KEYCLOAK="http://localhost:8080/realms/loan-origination"
PASS=0
FAIL=0
ASSESSMENT_POLL_INTERVAL=5
ASSESSMENT_MAX_WAIT=120  # seconds

# ── helpers ──────────────────────────────────────────────────────────────────

GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

pass() { echo -e "${GREEN}✓ $1${NC}"; PASS=$((PASS + 1)); }
fail() { echo -e "${RED}✗ $1${NC}"; FAIL=$((FAIL + 1)); }
info() { echo -e "${YELLOW}→ $1${NC}"; }

assert_eq() {
  local label="$1" expected="$2" actual="$3"
  if [ "$actual" = "$expected" ]; then
    pass "$label (got: $actual)"
  else
    fail "$label (expected: $expected, got: $actual)"
  fi
}

assert_not_empty() {
  local label="$1" actual="$2"
  if [ -n "$actual" ] && [ "$actual" != "null" ]; then
    pass "$label (got: $actual)"
  else
    fail "$label (got empty/null)"
  fi
}

get_token() {
  local username="$1" password="$2"
  curl -s -X POST "$KEYCLOAK/protocol/openid-connect/token" \
    -H "Content-Type: application/x-www-form-urlencoded" \
    -d "client_id=loan-origination-ui&grant_type=password&username=$username&password=$password" \
    | jq -r '.access_token'
}

# ── 0. health checks ──────────────────────────────────────────────────────────

info "0. Checking service health..."

KEYCLOAK_STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$KEYCLOAK/.well-known/openid-configuration")
assert_eq "Keycloak realm reachable" "200" "$KEYCLOAK_STATUS"

GATEWAY_STATUS=$(curl -s -o /dev/null -w "%{http_code}" "http://localhost:8081/actuator/health" 2>/dev/null || echo "000")
# API gateway may not expose actuator; just check it's up by trying a request
GATEWAY_UP=$(curl -s -o /dev/null -w "%{http_code}" "http://localhost:8081/" || echo "000")
if [ "$GATEWAY_UP" != "000" ]; then
  pass "API gateway reachable"
else
  fail "API gateway not reachable"
fi

# ── 1. authentication ─────────────────────────────────────────────────────────

info "1. Authenticating..."

SELLER_TOKEN=$(get_token "alice-seller" "seller123")
assert_not_empty "alice-seller token" "$SELLER_TOKEN"

BORROWER_TOKEN=$(get_token "bob-borrower" "borrower123")
assert_not_empty "bob-borrower token" "$BORROWER_TOKEN"

# ── 2. create property ────────────────────────────────────────────────────────

info "2. Creating property..."

PROPERTY_RESP=$(curl -s -X POST "$GATEWAY/api/v1/properties" \
  -H "Authorization: Bearer $SELLER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sellerId": "alice-seller",
    "address": {
      "street": "42 Maple Drive",
      "city": "Springfield",
      "state": "IL",
      "zip": "62701",
      "country": "US"
    },
    "propertyType": "SINGLE_FAMILY",
    "usage": "PRIMARY_RESIDENCE",
    "yearBuilt": 2015,
    "askingPrice": "480000.00",
    "ownershipStatus": "FREE_AND_CLEAR",
    "bedrooms": 4,
    "bathrooms": 3,
    "squareFootage": "2200.00",
    "description": "A well-maintained four-bedroom home."
  }')

PROPERTY_ID=$(echo "$PROPERTY_RESP" | jq -r '.propertyId')
assert_not_empty "Property created (propertyId)" "$PROPERTY_ID"

# ── 3. create loan application ────────────────────────────────────────────────

info "3. Creating loan application..."

LOAN_RESP=$(curl -s -X POST "$GATEWAY/api/v1/loan-applications" \
  -H "Authorization: Bearer $BORROWER_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"fullName\": \"Bob Borrower\",
    \"email\": \"bob@example.com\",
    \"phone\": \"+1-555-234-5678\",
    \"dateOfBirth\": \"1985-03-15\",
    \"ssn\": \"123-45-6789\",
    \"propertyId\": \"$PROPERTY_ID\",
    \"loanAmount\": \"384000.00\",
    \"loanPurpose\": \"Purchase primary residence\"
  }")

LOAN_ID=$(echo "$LOAN_RESP" | jq -r '.id')
LOAN_STATUS=$(echo "$LOAN_RESP" | jq -r '.status.value')
assert_not_empty "Loan application created (id)" "$LOAN_ID"
assert_eq "Loan application initial status" "SUBMITTED" "$LOAN_STATUS"

# ── 4. start assessment ───────────────────────────────────────────────────────

info "4. Starting assessment..."

ASSESS_RESP=$(curl -s -X POST "$GATEWAY/api/v1/assessments" \
  -H "Authorization: Bearer $BORROWER_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"loanApplicationId\": \"$LOAN_ID\"}")

ASSESSMENT_ID=$(echo "$ASSESS_RESP" | jq -r '.id')
INITIAL_STATUS=$(echo "$ASSESS_RESP" | jq -r '.status')
assert_not_empty "Assessment created (id)" "$ASSESSMENT_ID"
assert_eq "Assessment initial status" "ASSESSING" "$INITIAL_STATUS"

# ── 5. poll for final assessment result ───────────────────────────────────────

info "5. Polling for assessment result (up to ${ASSESSMENT_MAX_WAIT}s)..."

ELAPSED=0
FINAL_STATUS="ASSESSING"
while [ "$FINAL_STATUS" = "ASSESSING" ] && [ "$ELAPSED" -lt "$ASSESSMENT_MAX_WAIT" ]; do
  sleep "$ASSESSMENT_POLL_INTERVAL"
  ELAPSED=$((ELAPSED + ASSESSMENT_POLL_INTERVAL))
  POLL_RESP=$(curl -s "$GATEWAY/api/v1/assessments/$ASSESSMENT_ID" \
    -H "Authorization: Bearer $BORROWER_TOKEN")
  FINAL_STATUS=$(echo "$POLL_RESP" | jq -r '.status')
  info "  ...${ELAPSED}s elapsed, status: $FINAL_STATUS"
done

if [ "$FINAL_STATUS" = "ELIGIBLE" ] || [ "$FINAL_STATUS" = "INELIGIBLE" ]; then
  pass "Assessment completed with status: $FINAL_STATUS"
  REASON=$(echo "$POLL_RESP" | jq -r '.eligibilityReason // .llmDecision.reason // "none"')
  info "  Reason: $REASON"
elif [ "$FINAL_STATUS" = "FAILED" ]; then
  fail "Assessment ended in FAILED status"
  echo "  Full response: $(echo "$POLL_RESP" | jq .)"
else
  fail "Assessment timed out after ${ASSESSMENT_MAX_WAIT}s (last status: $FINAL_STATUS)"
fi

# ── 6. verify loan application status was updated ─────────────────────────────

info "6. Checking loan application status after assessment..."

LOAN_AFTER=$(curl -s "$GATEWAY/api/v1/loan-applications/$LOAN_ID" \
  -H "Authorization: Bearer $BORROWER_TOKEN")
LOAN_FINAL_STATUS=$(echo "$LOAN_AFTER" | jq -r '.status.value')

if [ "$FINAL_STATUS" = "ELIGIBLE" ]; then
  assert_eq "Loan application transitioned to PENDING_APPROVAL" "PENDING_APPROVAL" "$LOAN_FINAL_STATUS"
elif [ "$FINAL_STATUS" = "INELIGIBLE" ]; then
  assert_eq "Loan application transitioned to INELIGIBLE" "INELIGIBLE" "$LOAN_FINAL_STATUS"
else
  info "Skipping loan status check (assessment did not complete successfully)"
fi

# ── summary ───────────────────────────────────────────────────────────────────

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo -e "Results: ${GREEN}${PASS} passed${NC}, ${RED}${FAIL} failed${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

[ "$FAIL" -eq 0 ]
