# Ruin client releases

The current client source is in `client/ashido/`. The launcher source and
publishing script are in `launcher/`. This repository also carries the compiled
`RuinClient.jar` used by the launcher updater. The source snapshot covers the
client and launcher code; Minecraft and third-party dependencies are not
included here.

`release.properties` names the current client JAR and its SHA-256 hash. The
launcher fetches this file before starting the game, verifies the downloaded
JAR, and launches it from a versioned file. This works while another game
instance has an older JAR open. If the update server is unavailable, the
launcher uses its last verified download or the bundled copy.

Existing launcher installations need the updated `RuinLauncher.jar` once.
Replace `app/RuinLauncher.jar` with the copy in this repository and ensure
`app/update-url.txt` matches `launcher/update-url.txt`. Client updates then
download automatically when Launch Client is clicked.

To publish a new build, run `launcher/publish-release.ps1` from the source
workspace after rebuilding `dist/bundle/RuinClient.jar`. The script commits a
new release only when the JAR hash has changed, then pushes it if an `origin`
remote is configured.
