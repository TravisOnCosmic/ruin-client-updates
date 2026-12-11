# Ruin client releases

`release.properties` names the current client JAR and its SHA-256 hash. The
launcher fetches this file before starting the game, verifies the downloaded
JAR, and atomically replaces the installed JAR. It keeps the installed copy
when the update server is unavailable.

To publish a new build, run `launcher/publish-release.ps1` from the source
workspace after rebuilding `dist/bundle/RuinClient.jar`. The script commits a
new release only when the JAR hash has changed, then pushes it if an `origin`
remote is configured.
