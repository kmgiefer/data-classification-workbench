#!/bin/sh
# Checks a running stack from the outside, through the same port a browser uses.
# It uploads samples/customers.csv, so one dataset is left in the catalog.
# Usage: scripts/smoke-test.sh [base URL]
set -eu

base="${1:-http://localhost:3000}"
samples="$(dirname "$0")/../samples"

# check <what it proves> <expected status> <expected text> <curl arguments...>
check() {
    description="$1" expected_status="$2" expected_text="$3"
    shift 3
    response="$(curl -sS -w '\n%{http_code}' "$@")"
    status="${response##*
}"
    if [ "$status" != "$expected_status" ]; then
        echo "FAIL $description: expected status $expected_status, got $status" >&2
        exit 1
    fi
    case "$response" in
        *"$expected_text"*) echo "ok   $description" ;;
        *) echo "FAIL $description: response does not contain: $expected_text" >&2; exit 1 ;;
    esac
}

check "serves the app" 200 '<div id="root">' "$base/"
check "serves the app at a deep link" 200 '<div id="root">' "$base/datasets/1"
check "uploads and classifies a file" 201 '"classification":"CONTACT"' \
    -F "file=@$samples/customers.csv" "$base/api/datasets"
check "finds it by column name" 200 '"name":"customers"' "$base/api/datasets?q=zip_code"
check "explains a malformed file" 422 '"line":3' -F "file=@$samples/malformed.csv" "$base/api/datasets"

check "cannot be shown in a frame" 200 "frame-ancestors 'none'" -i "$base/"
check "refuses other host names" 403 '"code":"FORBIDDEN"' -H "Host: example.com" "$base/api/datasets"
check "refuses uploads from other websites" 403 '"code":"FORBIDDEN"' -H "Sec-Fetch-Site: cross-site" \
    -F "file=@$samples/customers.csv" "$base/api/datasets"

# The backend refuses the first of these, and nginx the second.
for megabytes in 11 13; do
    dd if=/dev/zero bs=1048576 count="$megabytes" 2>/dev/null |
        check "refuses a file of $megabytes MB" 413 '"code":"FILE_TOO_LARGE"' \
            -F "file=@-;filename=big.csv" "$base/api/datasets"
done
