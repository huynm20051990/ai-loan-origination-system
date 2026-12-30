#!/usr/bin/env bash
# seed-properties.sh — creates sample properties via the API for semantic search testing.
#
# Usage:
#   ./scripts/seed-properties.sh [BASE_URL] [KEYCLOAK_URL]
#
# Defaults:
#   BASE_URL=http://localhost:8081   (api-gateway)
#   KEYCLOAK_URL=http://localhost:8080
#
# Examples:
#   ./scripts/seed-properties.sh                                        # local docker compose
#   ./scripts/seed-properties.sh http://ec2-1-2-3-4.compute.amazonaws.com:8081 http://ec2-1-2-3-4.compute.amazonaws.com:8080
#
# Requirements: curl, jq
#
# Filter coverage:
#   city:         Austin (3), Miami (3), Denver (2), Seattle (2)
#   propertyType: single_family (5), condo (4), multi_family (2), commercial (1)
#   price:        \$320k – \$2.5M  (spread across both sides of common $500k threshold)
#   beds:         0 – 5          (spread across both sides of common > 2 threshold)
#
# Example queries to test filters:
#   "Modern house with more than 2 bedrooms over $500k in Austin"
#   "Affordable condo under $600k in Miami"
#   "Investment property with at least 4 bedrooms in any city"

set -euo pipefail

BASE_URL="${1:-http://localhost:8081}"
KEYCLOAK_URL="${2:-http://localhost:8080}"
REALM="loan-origination"
CLIENT_ID="loan-origination-ui"

SELLER_USER="alice-seller"
SELLER_PASS="seller123"

# ── Helpers ────────────────────────────────────────────────────────────────────
get_token() {
  local username="$1" password="$2"
  curl -sf \
    -d "client_id=${CLIENT_ID}" \
    -d "username=${username}" \
    -d "password=${password}" \
    -d "grant_type=password" \
    "${KEYCLOAK_URL}/realms/${REALM}/protocol/openid-connect/token" \
  | jq -r '.access_token'
}

create_property() {
  local token="$1" body="$2" label="$3"
  # Inject the real sellerId (Keycloak sub) at call time so single-quoted JSON bodies work.
  local body_with_id
  body_with_id=$(echo "$body" | jq --arg sid "$SELLER_ID" '.sellerId = $sid')
  local response
  response=$(curl -sf -w "\n%{http_code}" \
    -X POST "${BASE_URL}/api/v1/properties" \
    -H "Authorization: Bearer ${token}" \
    -H "Content-Type: application/json" \
    -d "${body_with_id}")

  local http_code body_text
  http_code=$(echo "$response" | tail -1)
  body_text=$(echo "$response" | head -n -1)

  if [[ "$http_code" == "201" ]]; then
    local id
    id=$(echo "$body_text" | jq -r '.propertyId')
    echo "  [OK] ${label} → ${id}"
  else
    echo "  [FAIL] ${label} → HTTP ${http_code}"
    echo "         ${body_text}"
  fi
}

# Decode the JWT payload (second segment) and extract a claim.
get_claim() {
  local token="$1" claim="$2"
  echo "$token" | cut -d. -f2 | tr '_-' '/+' | base64 -di 2>/dev/null | jq -r ".$claim"
}

# ── Main ───────────────────────────────────────────────────────────────────────
echo "==> Fetching seller token for ${SELLER_USER}..."
SELLER_TOKEN=$(get_token "$SELLER_USER" "$SELLER_PASS")
if [[ -z "$SELLER_TOKEN" || "$SELLER_TOKEN" == "null" ]]; then
  echo "ERROR: Failed to obtain token. Is Keycloak running at ${KEYCLOAK_URL}?"
  exit 1
fi
SELLER_ID=$(get_claim "$SELLER_TOKEN" "sub") || true
echo "    Token obtained. Seller ID (sub): ${SELLER_ID}"

echo ""
echo "==> Creating properties at ${BASE_URL}..."

# ════════════════════════════════════════════════════════════════
# AUSTIN — 3 properties: mix of types, prices, and bedroom counts
# Tests: city filter + price threshold + beds filter combinations
# ════════════════════════════════════════════════════════════════

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "123 Maple Street", "city": "Austin", "state": "TX", "zip": "78701", "country": "US" },
  "propertyType": "SINGLE_FAMILY",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2015,
  "askingPrice": 650000.00,
  "ownershipStatus": "FREE_AND_CLEAR",
  "bedrooms": 4,
  "bathrooms": 3,
  "squareFootage": 2400.00,
  "description": "Spacious suburban single-family home in a quiet neighbourhood with a large backyard, two-car garage, modern open-plan kitchen, and excellent school district. Perfect for families looking for comfort and space."
}' "Austin — single family \$650k 4bed (hits: price>500k, beds>2, city=austin)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "400 Congress Ave, Unit 12B", "city": "Austin", "state": "TX", "zip": "78701", "country": "US" },
  "propertyType": "CONDO",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2021,
  "askingPrice": 420000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 2,
  "bathrooms": 2,
  "squareFootage": 1050.00,
  "description": "Sleek downtown Austin condo steps from 6th Street and Lady Bird Lake. Floor-to-ceiling windows, rooftop pool, concierge, and bike storage. Great for professionals who want walkable urban living with South by Southwest energy."
}' "Austin — condo \$420k 2bed (hits: city=austin, price<500k)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "78 Barton Creek Blvd", "city": "Austin", "state": "TX", "zip": "78735", "country": "US" },
  "propertyType": "SINGLE_FAMILY",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2019,
  "askingPrice": 980000.00,
  "ownershipStatus": "FREE_AND_CLEAR",
  "bedrooms": 5,
  "bathrooms": 4,
  "squareFootage": 3900.00,
  "description": "Luxury modern home in Barton Creek with resort-style pool, chef kitchen, home theatre, and three-car garage. Located in a gated golf community with top-rated schools and easy access to downtown Austin."
}' "Austin — luxury single family \$980k 5bed (hits: price>500k, beds>2, beds>=4, city=austin)"

# ════════════════════════════════════════════════════════════════
# MIAMI — 3 properties: mix of condos and multi-family
# Tests: condo filter, investment filter, price range
# ════════════════════════════════════════════════════════════════

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "55 Ocean Drive, Unit 8A", "city": "Miami", "state": "FL", "zip": "33139", "country": "US" },
  "propertyType": "CONDO",
  "usage": "INVESTMENT",
  "yearBuilt": 2020,
  "askingPrice": 820000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 2,
  "bathrooms": 2,
  "squareFootage": 1100.00,
  "description": "Luxury beachfront condo on South Beach with stunning ocean views, floor-to-ceiling windows, resort-style pool and gym. High short-term rental income potential in one of Miamis most sought-after addresses."
}' "Miami — beachfront condo \$820k 2bed (hits: price>500k, condo)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "210 Brickell Key Drive, Unit 3C", "city": "Miami", "state": "FL", "zip": "33131", "country": "US" },
  "propertyType": "CONDO",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2018,
  "askingPrice": 490000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 1,
  "bathrooms": 1,
  "squareFootage": 780.00,
  "description": "Modern Brickell condo with Biscayne Bay views, open-plan living, stainless steel appliances, and access to a rooftop infinity pool. Walking distance to Whole Foods, Mary Brickell Village, and the financial district."
}' "Miami — Brickell condo \$490k 1bed (hits: price<500k, condo, city=miami)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "301 NW 7th Avenue", "city": "Miami", "state": "FL", "zip": "33136", "country": "US" },
  "propertyType": "MULTI_FAMILY",
  "usage": "INVESTMENT",
  "yearBuilt": 2008,
  "askingPrice": 1350000.00,
  "ownershipStatus": "INHERITED",
  "bedrooms": 8,
  "bathrooms": 6,
  "squareFootage": 4600.00,
  "description": "Fully occupied four-unit multi-family in rapidly appreciating Allapattah. Each unit rents for market rate. New roof (2022), updated plumbing, separate meters. Excellent cap rate and strong cash-on-cash return."
}' "Miami — multi-family \$1.35M 8bed (hits: price>500k, beds>2, multi_family)"

# ════════════════════════════════════════════════════════════════
# DENVER — 2 properties
# Tests: mountain/lifestyle queries + price threshold
# ════════════════════════════════════════════════════════════════

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "890 Pine Ridge Road", "city": "Denver", "state": "CO", "zip": "80203", "country": "US" },
  "propertyType": "SINGLE_FAMILY",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 1998,
  "askingPrice": 610000.00,
  "ownershipStatus": "FREE_AND_CLEAR",
  "bedrooms": 3,
  "bathrooms": 2,
  "squareFootage": 1900.00,
  "description": "Charming mountain-view home near hiking trails and ski resorts. Features a cosy fireplace, updated kitchen, wraparound deck for enjoying Rocky Mountain sunsets, and a finished basement ideal for a home office."
}' "Denver — mountain-view home \$610k 3bed (hits: price>500k, beds>2)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "14 Highland Park Court", "city": "Denver", "state": "CO", "zip": "80218", "country": "US" },
  "propertyType": "CONDO",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2016,
  "askingPrice": 375000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 2,
  "bathrooms": 1,
  "squareFootage": 920.00,
  "description": "Bright and cosy condo in the Capitol Hill neighbourhood with Cheesman Park views. Updated bathroom, in-unit laundry, assigned parking, and pet-friendly building. Close to coffee shops, breweries, and light rail."
}' "Denver — Capitol Hill condo \$375k 2bed (hits: price<500k, condo, city=denver)"

# ════════════════════════════════════════════════════════════════
# SEATTLE — 2 properties
# Tests: urban professional queries + price range
# ════════════════════════════════════════════════════════════════

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "22 Harbor View Court", "city": "Seattle", "state": "WA", "zip": "98101", "country": "US" },
  "propertyType": "CONDO",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2017,
  "askingPrice": 680000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 1,
  "bathrooms": 1,
  "squareFootage": 850.00,
  "description": "Sleek urban condo in downtown Seattle with Puget Sound views, concierge service, bike storage, and steps from Pike Place Market, coffee shops, and tech campuses. Perfect for young professionals and remote workers."
}' "Seattle — downtown condo \$680k 1bed (hits: price>500k, condo)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "5 Eastlake Ave E", "city": "Seattle", "state": "WA", "zip": "98102", "country": "US" },
  "propertyType": "SINGLE_FAMILY",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 2005,
  "askingPrice": 1100000.00,
  "ownershipStatus": "FREE_AND_CLEAR",
  "bedrooms": 4,
  "bathrooms": 3,
  "squareFootage": 2700.00,
  "description": "Contemporary craftsman home in Eastlake with Lake Union views, chef kitchen, home office, heated driveway, and EV charger. Walkable to South Lake Union tech hub, restaurants, and waterfront activities."
}' "Seattle — craftsman home \$1.1M 4bed (hits: price>500k, beds>2, single_family)"

# ════════════════════════════════════════════════════════════════
# EXTRAS — edge cases for filter boundary testing
# ════════════════════════════════════════════════════════════════

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "14 Innovation Blvd, Suite 300", "city": "San Francisco", "state": "CA", "zip": "94105", "country": "US" },
  "propertyType": "COMMERCIAL",
  "usage": "INVESTMENT",
  "yearBuilt": 2010,
  "askingPrice": 2500000.00,
  "ownershipStatus": "MORTGAGED",
  "bedrooms": 0,
  "bathrooms": 4,
  "squareFootage": 5000.00,
  "description": "Prime downtown San Francisco commercial office space in a Class A building. Open floor plan accommodating 60+ desks, conference rooms, rooftop terrace, and 24/7 security. Ideal for tech startups and established firms."
}' "San Francisco — commercial office \$2.5M (hits: commercial, price>500k)"

create_property "$SELLER_TOKEN" '{
  "sellerId": "placeholder",
  "address": { "street": "5500 Old Country Road", "city": "Burlington", "state": "VT", "zip": "05401", "country": "US" },
  "propertyType": "SINGLE_FAMILY",
  "usage": "PRIMARY_RESIDENCE",
  "yearBuilt": 1965,
  "askingPrice": 320000.00,
  "ownershipStatus": "INHERITED",
  "bedrooms": 3,
  "bathrooms": 1,
  "squareFootage": 1600.00,
  "description": "Classic New England farmhouse with original hardwood floors, stone fireplace, barn for storage, and three acres of land with apple orchard. Great fixer-upper potential in a peaceful rural Vermont setting."
}' "Burlington VT — farmhouse \$320k 3bed (hits: price<500k, beds>2)"

echo ""
echo "==> Done. Sample queries to verify filters:"
echo ""
echo "BORROWER_TOKEN=\$(curl -sf \\"
echo "  -d 'client_id=${CLIENT_ID}' -d 'username=bob-borrower' -d 'password=borrower123' -d 'grant_type=password' \\"
echo "  \"${KEYCLOAK_URL}/realms/${REALM}/protocol/openid-connect/token\" | jq -r '.access_token')"
echo ""
echo "# Should return Austin single-family homes >\$500k with >2 beds (2 results)"
echo "curl -s -X POST '${BASE_URL}/api/v1/properties/search' \\"
echo "  -H \"Authorization: Bearer \$BORROWER_TOKEN\" \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"query\": \"Modern house with more than 2 bedrooms over \$500k in Austin\"}' | jq ."
echo ""
echo "# Should return Miami condos under \$600k (1 result: Brickell \$490k)"
echo "curl -s -X POST '${BASE_URL}/api/v1/properties/search' \\"
echo "  -H \"Authorization: Bearer \$BORROWER_TOKEN\" \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"query\": \"Affordable condo under \$600k in Miami\"}' | jq ."
echo ""
echo "# Should return investment multi-family properties (Nashville + Miami multi-family)"
echo "curl -s -X POST '${BASE_URL}/api/v1/properties/search' \\"
echo "  -H \"Authorization: Bearer \$BORROWER_TOKEN\" \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"query\": \"Multi-family investment property with strong rental income\"}' | jq ."
