#!/bin/bash

# Quick FFUF Test for Coffee Shop API
# Simple script to get started with ffuf fuzzing

API_URL="${1:-http://localhost:8080}"
WORDLISTS_DIR="fuzzing/wordlists"

echo "🔍 Quick FFUF Test for Coffee Shop API"
echo "======================================"
echo "Target: $API_URL"
echo

# Check if ffuf is available
if ! command -v ffuf &> /dev/null; then
    echo "❌ ffuf is not installed. Install it with: brew install ffuf"
    exit 1
fi

echo "✅ ffuf is available"

# Quick endpoint discovery
echo
echo "🎯 Testing basic endpoints..."
ffuf -w "$WORDLISTS_DIR/endpoints.txt" \
     -u "$API_URL/FUZZ" \
     -mc 200,201,202,204,301,302,307,401,403,405 \
     -t 5 \
     -p 0.2 \
     -timeout 5 \
     -c

echo
echo "🎯 Testing API endpoints..."
ffuf -w "$WORDLISTS_DIR/endpoints.txt" \
     -u "$API_URL/api/FUZZ" \
     -mc 200,201,202,204,301,302,307,401,403,405 \
     -t 5 \
     -p 0.2 \
     -timeout 5 \
     -c

echo
echo "🎯 Testing product IDs (first 20)..."
ffuf -w "$WORDLISTS_DIR/ids.txt" \
     -u "$API_URL/api/products/FUZZ" \
     -mc 200,201,202,204,400,401,403,404,500 \
     -t 5 \
     -p 0.2 \
     -timeout 5 \
     -c \
     | head -20

echo
echo "✅ Quick test completed!"
echo "💡 For comprehensive testing, run: ./fuzzing/ffuf-coffee-shop.sh"
