# Contributing

Thanks for your interest in WristRoute.

## Reporting bugs

Open an issue with the app version, your device model and Android version,
steps to reproduce the problem, and a screenshot if helpful. Please do not
include passwords, API keys, tokens, keystores, or private data.

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep changes focused and match the existing Kotlin/Compose style.
3. Verify the build and tests before opening a pull request:

   ```bash
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```

4. Describe what changed and why in the pull request.

Please keep secrets, keystores, `local.properties`, `.idea/`, and compiled
APKs out of Git commits.
