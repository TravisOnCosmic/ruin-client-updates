# Ruin client releases

The current client source is in `client/ashido/`. The launcher source and
publishing script are in `launcher/`. This repository also carries the compiled
`RuinClient.jar` used by the launcher updater. The source snapshot covers the
client and launcher code; Minecraft and third-party dependencies are not
included here.

`release.properties` names the current client JAR and its SHA-256 hash. The
launcher fetches this file before starting the game, verifies the downloaded
JAR, and atomically replaces the installed JAR. It keeps the installed copy
when the update server is unavailable.

To publish a new build, run `launcher/publish-release.ps1` from the source
workspace after rebuilding `dist/bundle/RuinClient.jar`. The script commits a
new release only when the JAR hash has changed, then pushes it if an `origin`
remote is configured.
