#!/usr/bin/env bash
#
# package.sh - build a submission-ready ZIP of the entire project
#
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

# ---------------------------------------------------------------------------
# Submission zip is named with the student ID (per submission guideline).
# Usage:
#     bash scripts/package.sh                      # default -> ID-name.zip
#     bash scripts/package.sh 2024XXXX            # uses 2024XXXX-AttendanceManagementSystem.zip
#     bash scripts/package.sh --tar 2024XXXX      # builds .tar.gz instead of .zip
# ---------------------------------------------------------------------------
STUDENT_ID="${STUDENT_ID:-${1:-STUDENT_ID}}"
KIND="zip"
if [[ "${1:-}" == "--tar" ]]; then
    KIND="tar"
    STUDENT_ID="${2:-STUDENT_ID}"
fi

OUT="build/dist/${STUDENT_ID}-AttendanceManagementSystem.${KIND}"

# Build classes first
bash scripts/compile.sh

# Remove previous archive
rm -f "$OUT"
mkdir -p "$(dirname "$OUT")"

# Make sure the PDF lab report exists; regenerate from DOCX if missing.
if [[ ! -f "Lab_Report.pdf" && -f "Lab_Report.docx" ]] && command -v libreoffice >/dev/null 2>&1; then
    libreoffice --headless --convert-to pdf --outdir . Lab_Report.docx >/dev/null 2>&1 || true
fi

if [[ "$KIND" == "zip" ]] && command -v zip >/dev/null 2>&1; then
    zip -r "$OUT" \
        common server client resources src report scripts docs \
        Lab_Report.md Lab_Report.docx Lab_Report.pdf \
        README.md TESTING.md build.xml pom.xml .gitignore \
        -x "build/dist/*" "build/classes/*" "build/reports/*" "build/test-results/*" \
           "build/db-snapshot.json" "build/MockServer.*" 2>/dev/null || true
    echo "Packaged to $OUT"
else
    TAR_OUT="build/dist/${STUDENT_ID}-AttendanceManagementSystem.tar.gz"
    tar -czf "$TAR_OUT" \
        --exclude='build/classes' \
        --exclude='build/dist' \
        --exclude='build/db-snapshot.json' \
        --exclude='build/MockServer.*' \
        common server client resources src report scripts docs \
        Lab_Report.md Lab_Report.docx Lab_Report.pdf \
        README.md TESTING.md build.xml pom.xml .gitignore \
        2>/dev/null || true
    echo "Packaged to $TAR_OUT"
fi
