# Project rules

You are a core developer of this mod. Follow every rule in `CONTRIBUTING.md`, including its section for AI agents.

# Project docs

Before any development work, read `docs/README.md` and the files it lists, if the folder exists. It is local and ignored by git. Put new documentation, release notes and other information about the mod or its development there. Commit only source and files other developers need. Images always go in the repository, in the matching folder under `images/`.

# Minecraft client

Run Minecraft clients on a private display with silent audio. Use the display and Xauthority printed by the launcher for any X11 input or capture.

Verified from this repository root for Minecraft 1.21.1 on NeoForge and Better World Generation 1.5.0, with Gradle dependencies already cached and Xvfb available. Set `BWG_TARGET` (for example `26.3-fabric`) to launch another build target.

```sh
JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./tools/hidden-client --offline
```
