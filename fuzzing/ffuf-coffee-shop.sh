#!/bin/bash

# FFUF Fuzzing Script for Coffee Shop API
# This script performs comprehensive fuzzing tests using ffuf

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# Configuration
API_BASE_URL="${API_BASE_URL:-http://localhost:8080}"
REPORTS_DIR="fuzzing/reports"
WORDLISTS_DIR="fuzzing/wordlists"
THREADS="${THREADS:-10}"
DELAY="${DELAY:-0.1}"
TIMEOUT="${TIMEOUT:-10}"

# Function to print colored output
print_status() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_header() {
    echo -e "${CYAN}=== $1 ===${NC}"
}

# Check dependencies
check_dependencies() {
    print_status "Checking dependencies..."
    
    if ! command -v ffuf &> /dev/null; then
        print_error "ffuf is not installed. Install it with: brew install ffuf"
        exit 1
    fi
    
    if ! command -v curl &> /dev/null; then
        print_error "curl is not installed"
        exit 1
    fi
    
    print_success "All dependencies are available"
}

# Check if API is running
check_api() {
    print_status "Checking if API is running at $API_BASE_URL..."
    
    if curl -s --connect-timeout 5 "$API_BASE_URL/actuator/health" > /dev/null 2>&1; then
        print_success "API is running and accessible"
    elif curl -s --connect-timeout 5 "$API_BASE_URL/api/products" > /dev/null 2>&1; then
        print_success "API is running and accessible"
    else
        print_warning "API might not be running at $API_BASE_URL"
        print_warning "Make sure your Coffee Shop API is running before fuzzing"
        read -p "Continue anyway? (y/n): " -n 1 -r
        echo
        if [[ ! $REPLY =~ ^[Yy]$ ]]; then
            exit 1
        fi
    fi
}

# Create reports directory
setup_reports() {
    print_status "Setting up reports directory..."
    mkdir -p "$REPORTS_DIR"
    rm -f "$REPORTS_DIR"/*.txt "$REPORTS_DIR"/*.json 2>/dev/null || true
    print_success "Reports directory ready: $REPORTS_DIR"
}

# Directory/Endpoint Discovery
fuzz_directories() {
    print_header "Directory and Endpoint Discovery"
    
    print_status "Fuzzing for hidden directories and endpoints..."
    ffuf -w "$WORDLISTS_DIR/endpoints.txt" \
         -u "$API_BASE_URL/FUZZ" \
         -mc 200,201,202,204,301,302,307,401,403,405 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/directories.json" \
         -of json \
         -s
    
    print_success "Directory fuzzing completed"
}

# API Endpoint Discovery
fuzz_api_endpoints() {
    print_header "API Endpoint Discovery"
    
    print_status "Fuzzing API endpoints..."
    ffuf -w "$WORDLISTS_DIR/endpoints.txt" \
         -u "$API_BASE_URL/api/FUZZ" \
         -mc 200,201,202,204,301,302,307,401,403,405 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/api_endpoints.json" \
         -of json \
         -s
    
    print_success "API endpoint fuzzing completed"
}

# Product ID Fuzzing
fuzz_product_ids() {
    print_header "Product ID Fuzzing"
    
    print_status "Fuzzing product IDs..."
    ffuf -w "$WORDLISTS_DIR/ids.txt" \
         -u "$API_BASE_URL/api/products/FUZZ" \
         -mc 200,201,202,204,400,401,403,404,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/product_ids.json" \
         -of json \
         -s
    
    print_success "Product ID fuzzing completed"
}

# Order ID Fuzzing
fuzz_order_ids() {
    print_header "Order ID Fuzzing"
    
    print_status "Fuzzing order IDs..."
    ffuf -w "$WORDLISTS_DIR/ids.txt" \
         -u "$API_BASE_URL/api/orders/FUZZ" \
         -mc 200,201,202,204,400,401,403,404,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/order_ids.json" \
         -of json \
         -s
    
    print_success "Order ID fuzzing completed"
}

# Parameter Fuzzing
fuzz_parameters() {
    print_header "Parameter Fuzzing"
    
    print_status "Fuzzing GET parameters on products endpoint..."
    ffuf -w "$WORDLISTS_DIR/parameters.txt" \
         -u "$API_BASE_URL/api/products?FUZZ=test" \
         -mc 200,201,202,204,400,401,403,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/get_parameters.json" \
         -of json \
         -s
    
    print_status "Fuzzing GET parameters on orders endpoint..."
    ffuf -w "$WORDLISTS_DIR/parameters.txt" \
         -u "$API_BASE_URL/api/orders?FUZZ=test" \
         -mc 200,201,202,204,400,401,403,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/order_parameters.json" \
         -of json \
         -s
    
    print_success "Parameter fuzzing completed"
}

# Header Fuzzing
fuzz_headers() {
    print_header "HTTP Header Fuzzing"
    
    print_status "Fuzzing HTTP headers..."
    ffuf -w "$WORDLISTS_DIR/parameters.txt" \
         -u "$API_BASE_URL/api/products" \
         -H "FUZZ: test" \
         -mc 200,201,202,204,400,401,403,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/headers.json" \
         -of json \
         -s
    
    print_success "Header fuzzing completed"
}

# POST Data Fuzzing (JSON)
fuzz_post_data() {
    print_header "POST Data Fuzzing"
    
    print_status "Fuzzing JSON POST data on products endpoint..."
    
    # Create temporary JSON payloads
    cat > /tmp/json_payloads.txt << 'EOF'
{"name":"FUZZ","price":10.99}
{"FUZZ":"test","price":10.99}
{"name":"test","FUZZ":10.99}
{"name":"test","price":"FUZZ"}
EOF
    
    ffuf -w "$WORDLISTS_DIR/payloads.txt" \
         -u "$API_BASE_URL/api/products" \
         -X POST \
         -H "Content-Type: application/json" \
         -d '{"name":"FUZZ","price":10.99}' \
         -mc 200,201,202,204,400,401,403,422,500 \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/post_data.json" \
         -of json \
         -s
    
    rm -f /tmp/json_payloads.txt
    print_success "POST data fuzzing completed"
}

# SQL Injection Testing
fuzz_sql_injection() {
    print_header "SQL Injection Testing"
    
    print_status "Testing for SQL injection vulnerabilities..."
    ffuf -w "$WORDLISTS_DIR/payloads.txt" \
         -u "$API_BASE_URL/api/products/FUZZ" \
         -mc 200,201,202,204,400,401,403,500 \
         -fr "error|exception|mysql|postgresql|sql|database|syntax" \
         -t "$THREADS" \
         -p "$DELAY" \
         -timeout "$TIMEOUT" \
         -o "$REPORTS_DIR/sql_injection.json" \
         -of json \
         -s
    
    print_success "SQL injection testing completed"
}

# Generate summary report
generate_summary() {
    print_header "Generating Summary Report"
    
    local summary_file="$REPORTS_DIR/ffuf_summary.txt"
    
    cat > "$summary_file" << EOF
FFUF Fuzzing Summary Report
===========================
Generated: $(date)
Target: $API_BASE_URL
Test Environment: $(uname -a)
FFUF Version: $(ffuf -V 2>&1 | head -n 1)

Test Categories Executed:
1. Directory and Endpoint Discovery
2. API Endpoint Discovery  
3. Product ID Fuzzing
4. Order ID Fuzzing
5. Parameter Fuzzing
6. HTTP Header Fuzzing
7. POST Data Fuzzing
8. SQL Injection Testing

Results Summary:
EOF

    # Count results from JSON files
    for json_file in "$REPORTS_DIR"/*.json; do
        if [ -f "$json_file" ]; then
            local filename=$(basename "$json_file" .json)
            local count=$(jq '.results | length' "$json_file" 2>/dev/null || echo "0")
            echo "- $filename: $count findings" >> "$summary_file"
        fi
    done
    
    cat >> "$summary_file" << EOF

Detailed reports available in: $REPORTS_DIR

Security Notes:
- Check for unexpected 200/201 responses in sensitive endpoints
- Review 500 errors for information disclosure
- Investigate any SQL error messages
- Validate input sanitization based on results

Next Steps:
1. Review JSON reports for detailed findings
2. Investigate any suspicious responses manually
3. Test identified vulnerabilities with specialized tools
4. Implement fixes for discovered issues
EOF

    print_success "Summary report generated: $summary_file"
    
    # Display quick summary
    echo
    print_status "=== FFUF FUZZING RESULTS ==="
    for json_file in "$REPORTS_DIR"/*.json; do
        if [ -f "$json_file" ]; then
            local filename=$(basename "$json_file" .json)
            local count=$(jq '.results | length' "$json_file" 2>/dev/null || echo "0")
            echo "$filename: $count findings"
        fi
    done
    echo
}

# Main execution function
run_all_tests() {
    print_header "FFUF Coffee Shop API Fuzzing Suite"
    
    check_dependencies
    check_api
    setup_reports
    
    fuzz_directories
    fuzz_api_endpoints
    fuzz_product_ids
    fuzz_order_ids
    fuzz_parameters
    fuzz_headers
    fuzz_post_data
    fuzz_sql_injection
    
    generate_summary
    
    print_success "All fuzzing tests completed!"
    print_status "Check reports in: $REPORTS_DIR"
    
    # Optional: Open reports directory (macOS)
    if [[ "$OSTYPE" == "darwin"* ]]; then
        read -p "Open reports directory? (y/n): " -n 1 -r
        echo
        if [[ $REPLY =~ ^[Yy]$ ]]; then
            open "$REPORTS_DIR"
        fi
    fi
}

# Handle script arguments
case "${1:-}" in
    "directories"|"dirs")
        print_status "Running directory fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_directories
        ;;
    "endpoints"|"api")
        print_status "Running API endpoint fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_api_endpoints
        ;;
    "ids")
        print_status "Running ID fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_product_ids && fuzz_order_ids
        ;;
    "parameters"|"params")
        print_status "Running parameter fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_parameters
        ;;
    "headers")
        print_status "Running header fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_headers
        ;;
    "post")
        print_status "Running POST data fuzzing only..."
        check_dependencies && check_api && setup_reports && fuzz_post_data
        ;;
    "sqli"|"sql")
        print_status "Running SQL injection testing only..."
        check_dependencies && check_api && setup_reports && fuzz_sql_injection
        ;;
    "help"|"-h"|"--help")
        echo "Usage: $0 [directories|endpoints|ids|parameters|headers|post|sqli|help]"
        echo
        echo "Options:"
        echo "  directories  - Fuzz for hidden directories and endpoints"
        echo "  endpoints    - Fuzz API endpoints"
        echo "  ids          - Fuzz product and order IDs"
        echo "  parameters   - Fuzz GET parameters"
        echo "  headers      - Fuzz HTTP headers"
        echo "  post         - Fuzz POST data"
        echo "  sqli         - Test for SQL injection"
        echo "  help         - Show this help message"
        echo
        echo "Environment Variables:"
        echo "  API_BASE_URL - Base URL for the API (default: http://localhost:8080)"
        echo "  THREADS      - Number of threads (default: 10)"
        echo "  DELAY        - Delay between requests (default: 100ms)"
        echo "  TIMEOUT      - Request timeout (default: 10s)"
        echo
        echo "If no option is provided, all tests will be executed."
        exit 0
        ;;
    *)
        run_all_tests
        ;;
esac
