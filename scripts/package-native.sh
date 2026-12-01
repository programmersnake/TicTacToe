#!/usr/bin/env bash
set -euo pipefail

# Builds a portable standalone desktop application (jpackage --type app-image)
# with a custom bundled Java 25 runtime and packages it into a ready-to-run .zip archive:
#   - macOS : target/dist/TicTacToe-macOS-<version>.zip  (extract -> TicTacToe-macOS.app)
#   - Linux : target/dist/TicTacToe-Linux-<version>.zip  (extract -> TicTacToe-Linux/bin/TicTacToe)
#
# Usage:
#   ./scripts/package-native.sh [version]
# Environment overrides:
#   MVN_BIN - path to mvn executable (defaults to "mvn")

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${PROJECT_ROOT}"

MVN_CMD="${MVN_BIN:-mvn}"
RAW_VERSION="${1:-${APP_VERSION:-1.0.0}}"
CLEAN_VERSION="$(echo "${RAW_VERSION#v}" | sed -E 's/-.*$//')"
if [[ "${CLEAN_VERSION}" =~ ^[0-9]+$ ]]; then
    CLEAN_VERSION="${CLEAN_VERSION}.0.0"
elif [[ "${CLEAN_VERSION}" =~ ^[0-9]+\.[0-9]+$ ]]; then
    CLEAN_VERSION="${CLEAN_VERSION}.0"
fi

if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME}/bin/jpackage" ]]; then
    JPACKAGE_BIN="${JAVA_HOME}/bin/jpackage"
else
    JPACKAGE_BIN="jpackage"
fi

OS_NAME="$(uname -s)"
APP_NAME="TicTacToe"
EXTRA_ARGS=()

case "${OS_NAME}" in
    Darwin*)
        ICON_PATH="${PROJECT_ROOT}/packaging/icons/icon.icns"
        OUTPUT_NAME="TicTacToe-macOS"
        EXTRA_ARGS+=(--mac-package-identifier "com.dkostin.tictactoe")
        ;;
    *)
        ICON_PATH="${PROJECT_ROOT}/packaging/icons/icon.png"
        OUTPUT_NAME="TicTacToe-Linux"
        ;;
esac

echo "==> [1/4] Building modular JAR & staging runtime modules (version ${CLEAN_VERSION})..."
"${MVN_CMD}" -B clean package -Pjpackage-prep -DskipTests

MODS_DIR="${PROJECT_ROOT}/target/jpackage-mods"
DIST_DIR="${PROJECT_ROOT}/target/dist"
rm -rf "${DIST_DIR}"
mkdir -p "${DIST_DIR}"

# Remove empty (<2 KB) classifier-less OpenJFX parent stub JARs so jlink sees only platform modules
find "${MODS_DIR}" -name 'javafx-*.jar' -size -2k -delete

# Copy the compiled modular application JAR into the module path
cp "${PROJECT_ROOT}"/target/TicTacToe-*.jar "${MODS_DIR}/"

echo "==> [2/4] Running jpackage (--type app-image)..."
"${JPACKAGE_BIN}" \
    --type "app-image" \
    --name "${APP_NAME}" \
    --app-version "${CLEAN_VERSION}" \
    --vendor "TicTacToe Tactical" \
    --description "Tactical Tic-Tac-Toe with Minimax AI, 3x3-7x7 Boards, Undo/Redo, and Match History" \
    --dest "${DIST_DIR}" \
    --module-path "${MODS_DIR}" \
    --module "com.dkostin.tictactoe/com.dkostin.tictactoe.TicTacToeApplication" \
    --add-modules "ch.qos.logback.classic" \
    --java-options "--enable-native-access=javafx.graphics" \
    --icon "${ICON_PATH}" \
    ${EXTRA_ARGS[@]+"${EXTRA_ARGS[@]}"}

echo "==> [3/4] Smoke-checking generated native launcher & creating portable .zip archive..."
cd "${DIST_DIR}"
ZIP_NAME="${OUTPUT_NAME}-${CLEAN_VERSION}.zip"

if [[ "${OS_NAME}" == "Darwin"* ]]; then
    mv "${APP_NAME}.app" "${OUTPUT_NAME}.app"
    test -x "${OUTPUT_NAME}.app/Contents/MacOS/${APP_NAME}"
    ditto -c -k --keepParent "${OUTPUT_NAME}.app" "${ZIP_NAME}"
else
    mv "${APP_NAME}" "${OUTPUT_NAME}"
    test -x "${OUTPUT_NAME}/bin/${APP_NAME}"
    zip -ryq "${ZIP_NAME}" "${OUTPUT_NAME}"
fi

echo "==> [4/4] Portable release archive ready: ${DIST_DIR}/${ZIP_NAME}"
ls -lh "${DIST_DIR}/${ZIP_NAME}"
