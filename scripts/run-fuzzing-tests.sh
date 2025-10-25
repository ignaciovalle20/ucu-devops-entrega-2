#!/bin/bash

# Fuzzing Test Runner Script
# This script runs comprehensive fuzzing tests for the Coffee Shop API

set -e

echo "🔍 Starting Fuzzing Tests for Coffee Shop API"
echo "=============================================="

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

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

# Check if Maven is available
if ! command -v mvn &> /dev/null; then
    print_error "Maven is not installed or not in PATH"
    exit 1
fi

# Check if Java is available
if ! command -v java &> /dev/null; then
    print_error "Java is not installed or not in PATH"
    exit 1
fi

print_status "Java version:"
java -version

print_status "Maven version:"
mvn -version

# Create reports directory
REPORTS_DIR="target/fuzzing-reports"
mkdir -p "$REPORTS_DIR"

print_status "Reports will be saved to: $REPORTS_DIR"

# Function to run fuzzing tests with different configurations
run_fuzzing_tests() {
    local test_type="$1"
    local tries="$2"
    local description="$3"
    
    print_status "Running $description (tries: $tries)"
    
    # Set system properties for jqwik
    export MAVEN_OPTS="-Djqwik.tries.default=$tries -Djqwik.maxdiscardratio.default=10 -Xmx2g"
    
    # Run the fuzzing tests
    if mvn test -Pfuzzing -Dtest="*FuzzTest" \
        -Djqwik.tries.default="$tries" \
        -Djqwik.maxdiscardratio.default=10 \
        -Dmaven.test.failure.ignore=true \
        -Dsurefire.reportFormat=xml \
        -Dsurefire.reportsDirectory="$REPORTS_DIR/$test_type"; then
        print_success "$description completed successfully"
    else
        print_warning "$description completed with some failures (check reports)"
    fi
    
    # Copy test results
    if [ -d "target/surefire-reports" ]; then
        cp -r target/surefire-reports/* "$REPORTS_DIR/$test_type/" 2>/dev/null || true
    fi
}

# Function to generate summary report
generate_summary() {
    print_status "Generating fuzzing test summary..."
    
    local summary_file="$REPORTS_DIR/fuzzing-summary.txt"
    
    cat > "$summary_file" << EOF
Fuzzing Test Summary Report
===========================
Generated: $(date)
Test Environment: $(uname -a)
Java Version: $(java -version 2>&1 | head -n 1)
Maven Version: $(mvn -version 2>&1 | head -n 1)

Test Categories Executed:
1. Quick Smoke Tests (100 tries per property)
2. Standard Security Tests (500 tries per property)
3. Intensive Stress Tests (1000 tries per property)

Test Coverage:
- Product API endpoints (CREATE, READ, UPDATE, DELETE)
- Order API endpoints (CREATE, READ, LIST)
- Input validation and sanitization
- SQL injection attempts
- XSS (Cross-Site Scripting) attempts
- Path traversal attempts
- Command injection attempts
- Buffer overflow attempts
- Malformed JSON handling
- Invalid HTTP headers
- Concurrent request handling
- Response time validation
- Information disclosure detection

Security Checks:
- Stack trace leakage detection
- Database error exposure
- Path disclosure prevention
- Sensitive information in responses
- Error message sanitization

EOF

    # Count test results
    local total_tests=0
    local passed_tests=0
    local failed_tests=0
    local error_tests=0
    
    for report_dir in "$REPORTS_DIR"/*/; do
        if [ -d "$report_dir" ]; then
            for xml_file in "$report_dir"/*.xml; do
                if [ -f "$xml_file" ]; then
                    local tests=$(grep -o 'tests="[0-9]*"' "$xml_file" | cut -d'"' -f2 || echo "0")
                    local failures=$(grep -o 'failures="[0-9]*"' "$xml_file" | cut -d'"' -f2 || echo "0")
                    local errors=$(grep -o 'errors="[0-9]*"' "$xml_file" | cut -d'"' -f2 || echo "0")
                    
                    total_tests=$((total_tests + tests))
                    failed_tests=$((failed_tests + failures))
                    error_tests=$((error_tests + errors))
                fi
            done
        fi
    done
    
    passed_tests=$((total_tests - failed_tests - error_tests))
    
    cat >> "$summary_file" << EOF

Test Results Summary:
- Total Tests: $total_tests
- Passed: $passed_tests
- Failed: $failed_tests
- Errors: $error_tests
- Success Rate: $(( passed_tests * 100 / (total_tests == 0 ? 1 : total_tests) ))%

Detailed reports available in: $REPORTS_DIR

EOF

    print_success "Summary report generated: $summary_file"
    
    # Display summary
    echo
    print_status "=== FUZZING TEST RESULTS ==="
    echo "Total Tests: $total_tests"
    echo "Passed: $passed_tests"
    echo "Failed: $failed_tests"
    echo "Errors: $error_tests"
    echo "Success Rate: $(( passed_tests * 100 / (total_tests == 0 ? 1 : total_tests) ))%"
    echo
}

# Main execution
main() {
    print_status "Starting fuzzing test suite..."
    
    # Clean previous results
    rm -rf "$REPORTS_DIR"
    mkdir -p "$REPORTS_DIR"
    
    # Run different test configurations
    run_fuzzing_tests "smoke" "100" "Quick Smoke Tests"
    run_fuzzing_tests "security" "500" "Standard Security Tests"
    run_fuzzing_tests "stress" "1000" "Intensive Stress Tests"
    
    # Generate summary
    generate_summary
    
    print_success "Fuzzing tests completed!"
    print_status "Check the reports in: $REPORTS_DIR"
    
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
    "quick")
        print_status "Running quick fuzzing tests only..."
        run_fuzzing_tests "quick" "50" "Quick Fuzzing Tests"
        ;;
    "security")
        print_status "Running security-focused fuzzing tests only..."
        run_fuzzing_tests "security" "500" "Security Fuzzing Tests"
        ;;
    "stress")
        print_status "Running stress fuzzing tests only..."
        run_fuzzing_tests "stress" "2000" "Stress Fuzzing Tests"
        ;;
    "help"|"-h"|"--help")
        echo "Usage: $0 [quick|security|stress|help]"
        echo
        echo "Options:"
        echo "  quick    - Run quick fuzzing tests (50 tries per property)"
        echo "  security - Run security-focused tests (500 tries per property)"
        echo "  stress   - Run intensive stress tests (2000 tries per property)"
        echo "  help     - Show this help message"
        echo
        echo "If no option is provided, all test types will be executed."
        exit 0
        ;;
    *)
        main
        ;;
esac
