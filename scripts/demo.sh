#!/usr/bin/env bash
set -euo pipefail

API="http://localhost:8080/api/v1"

openssl ecparam -name prime256v1 -genkey -noout -out device.key
PUBLIC_KEY=$(openssl ec -in device.key -pubout -outform DER 2>/dev/null | base64 | tr -d '\n')

DEVICE_ID=$(curl -s -X POST "$API/devices" \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"demo tracker\",\"type\":\"TRACKER\",\"uniqueIdentifier\":\"demo-$(date +%s)\",\"publicKey\":\"$PUBLIC_KEY\"}" \
  | grep -o '"id":"[^"]*"' | cut -d'"' -f4)
echo "registered device: $DEVICE_ID"

LATITUDE="52.193633"
LONGITUDE="20.929910"
TIMESTAMP=$(date -u +"%Y-%m-%dT%H:%M:%SZ")

# the signed string always uses 8 decimal places, regardless of the JSON body's own precision
MESSAGE="${DEVICE_ID}|$(printf "%.8f" "$LATITUDE")|$(printf "%.8f" "$LONGITUDE")|${TIMESTAMP}"
SIGNATURE=$(printf '%s' "$MESSAGE" | openssl dgst -sha256 -sign device.key | base64 | tr -d '\n')

echo "submitting location..."
curl -s -X POST "$API/devices/$DEVICE_ID/locations" \
  -H "Content-Type: application/json" \
  -H "X-Signature: $SIGNATURE" \
  -d "{\"latitude\":$LATITUDE,\"longitude\":$LONGITUDE,\"timestamp\":\"$TIMESTAMP\"}" \
  -w "status: %{http_code}\n" -o /dev/null

echo "current position:"
curl -s "$API/devices/$DEVICE_ID/locations/current"
echo
