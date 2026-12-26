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

The share ZIP includes the Minecraft 1.8 assets under `app/assets/`, next to
the client JAR. The launcher uses that bundled directory when present and
falls back to the Minecraft installation's assets otherwise. Run
`launcher/build-share.ps1` in the source workspace to rebuild the ZIP from a
local Minecraft 1.8 asset installation. The asset files are not committed to
this source and update repository.

For the official Minecraft Launcher, use `Ruin-1.8.9-versions.zip`.
Extract its `Ruin-1.8.9` folder into the launcher's `versions` directory,
restart the launcher, and create an Installation with the `Ruin-1.8.9` version.
This package uses the official launcher for authentication, assets, libraries,
and platform native files. It requires Java 17; the client JAR in this package
must be replaced manually for future updates. `launcher/build-version.ps1`
rebuilds the ZIP from the local 1.8.9 version metadata and client JAR.

For Apple Silicon Macs, `Ruin-1.8.9-mac-versions.zip` includes a verified Intel
Java 17 runtime alongside the same version folder. After extracting it into
`versions`, select its bundled `bin/java` in the Installation's Java Executable
setting. This pairs the legacy Intel Minecraft 1.8.9 native libraries with an
Intel JVM under Rosetta. `launcher/build-mac-version.ps1` builds this variant.

The Skeet click GUI has Friends and Configs pages inside its sidebar panel. Configs
save to `Ruin/Configs/<name>.ruinconfig` in the selected Minecraft folder. One
file contains module settings, HUD positions and labels, visual colors, GUI
theme, and font settings. Copy that file to another installation and use
Configs > Import (or place it in its Configs folder) to load it. Accounts and
friend lists stay separate from shared configs.

To publish a new build, run `launcher/publish-release.ps1` from the source
workspace after rebuilding `dist/bundle/RuinClient.jar`. The script commits a
new release only when the JAR hash has changed, then pushes it if an `origin`
remote is configured.
