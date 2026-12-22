# Contributing to Better World Generation

Thanks for helping. Bug reports, fixes, translations and new features are all welcome.

These rules apply to everyone who works on the mod, its core developers included. [Rules for core developers](#rules-for-core-developers) adds the few extra rules that only make sense for the people who run the project.

- **Core developers:** the maintainer, Daniil ([DafiO999](https://github.com/DafiO999)), and the AI coding agents working in the maintainer's sessions.
- **Contributors:** everyone else.

## Before you start

- **Bugs:** search the [issues](https://github.com/DafiO999/minecraftbetterworldgen/issues) first, then open a bug report with the template.
- **Small changes** such as typo fixes, translations and clear bug fixes can go straight to a pull request.
- **Features and large changes:** open an issue first and wait for a core developer to agree on the approach. A large pull request that nobody discussed may be closed, however good the code is.
- **Security problems:** don't open a public issue. See [SECURITY.md](SECURITY.md).

Everyone taking part follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## Ground rules

### Worlds stay stable

Players keep the same world for months, so generation must never shift under them.

- The same seed, settings and Minecraft version give the same world. If a change alters terrain or biomes, worlds created before it keep generating with the old behaviour, so no seams appear at the edge of explored land. See how older worlds are handled in the [README](README.md#worlds-created-with-older-versions).
- A Natural world with every Advanced setting at Vanilla generates exactly like vanilla.
- Only the Overworld changes. The Nether and the End stay vanilla.
- Never reuse or renumber a setting's share `code`. Existing share codes, presets, `level.dat` settings and `server.json` keys keep loading.

### Every Minecraft target builds

- `src/` is shared by every Minecraft version. Code that differs between versions goes in `//#if` blocks, kept mostly in `compat/Compat.java` and `client/BaseScreen.java`.
- Commit `src/` in the form for the `active_target` in `gradle.properties` (currently 1.21.1-neoforge). If you ran `./gradlew :<target>:activate` for another target, switch back before you commit.
- One jar per Minecraft version and loader: no jar covers several Minecraft versions or loaders. Don't release a target without building and smoke-testing it.

### Code

- Follow the style of the code around you: 4-space indentation, clear names, small focused classes.
- Comments explain why, not what. Document any public method or constant whose meaning isn't obvious from its name.
- The mod requires only its mod loader (Fabric, Forge or NeoForge, depending on the jar) and, on Fabric, Fabric API. Discuss any new dependency in an issue first.
- The mod runs on clients and dedicated servers. Keep client-only classes out of code that runs on the server.
- Generation code runs for every column of every chunk. Avoid allocations and repeated work in those paths, and measure chunk time with the smoke test when you touch them.

### Text players see

- Write interface text in plain language for players. Show technical details, such as internal names or noise values, only where the player asks for them, as `/betterworldgen info` does.
- Every string goes in `en_us.json`, and every language file has exactly the same keys; a test checks this. If you can't translate a new string, use the English text in the other files and say so in the pull request.
- Changelog entries and release notes describe what changes for players, not how the code changed.

### Images

- Images belong in the repository, in the folder for their use: README screenshots in `images/screenshots/`, CurseForge artwork in `images/curseforge/`, and textures the mod loads in `src/main/resources/assets/betterworldgen/`.
- Every screenshot is taken in the game. Cropping and resizing are fine; generated, painted-over or composited images are not.
- Save screenshots as JPEG and keep each one to a few hundred KB.

### What goes in the repository

Commit only source and the files other developers need: code, resources, build files, CI, tests, scripts, images, `README.md`, `CHANGELOG.md` and `LICENSE`.

Keep these out: IDE settings, `run/` folders, logs, worlds, built jars, videos, personal notes and local documentation. Never commit passwords, tokens or other secrets.

### AI tools

The mod is developed with the help of AI tools, and you may use them too.

- You are the author of what you submit. Read, understand and test every line before you open a pull request, and be ready to explain any of it in review.
- AI-assisted changes meet the same standard as any other change: the same tests, the same review.
- Commit under your own name. Don't add AI tools as co-authors and don't add "Generated with" lines to commits or pull requests.
- Don't use AI-generated images. See [Images](#images).

## Branches

- `main` is always releasable: it builds, its tests pass and its jars work. Nobody pushes to `main` directly; every change arrives through a pull request.
- Start each change on its own branch from the latest `main`. Contributors branch in their fork, core developers in this repository.
- Name branches in short kebab-case that says what they change, for example `fix-nether-climate`, `tectonic-ocean-depth` or `translate-ja-jp`.
- To update a branch, rebase it onto `main` instead of merging `main` into it.
- Delete the branch once it is merged.

## Commits

- Write the subject in the imperative mood, start it with a capital letter, leave out the final period and keep it under about 72 characters. Say what changes, ideally for the player:
  - `Keep 26.3 climate settings out of the Nether`
  - `Stop tracking local run logs and promo material`
- Add a body when the reason isn't obvious. Explain why, wrapped at 72 characters.
- Make one logical change per commit. Every commit builds and passes the tests.
- Don't mix reformatting or unrelated cleanup into a change.
- Release commits are titled `Release X.Y.Z: <short summary>` and are made only by core developers.

## Pull requests

- **Title:** written like a commit subject. It becomes the commit message when the pull request is squashed.
- **Description:**
  - what changes for players, and why
  - how you tested it: Minecraft versions, presets or share codes, and smoke-test numbers before and after for generation changes
  - screenshots taken in the game for anything visible
  - the issue it closes, for example `Fixes #12`
- Keep each pull request to one topic. Open it as a draft if you want early feedback.
- Update `README.md` in the same pull request when your change adds or changes something it describes, such as a setting, a supported version or compatibility with another mod. New screenshots follow the [Images](#images) rules.
- Don't change `mod_version` or add a release section to `CHANGELOG.md`; core developers do both when releasing. The player-facing summary in your description is what goes into the changelog.
- CI must pass: the build, unit tests, smoke tests and design tests on every released target.
- Answer review comments by pushing new commits. Don't force-push while a review is in progress unless a reviewer asks you to rebase.
- Pull requests are squash-merged, which keeps the history of `main` linear.

## Testing

Run these before you open a pull request:

```bash
./gradlew build
```

```bash
scripts/smoke-test.sh 1.21.1 highlands
```

`build` compiles and tests every target. For generation changes, also run the smoke test on a 26.4 target and the design test (see [Testing](README.md#testing) in the README). Add unit tests for new logic in `WorldPlan`, `NoiseTransforms`, share codes and settings.

For changes to the World Generation screen, test in the client with `./gradlew :1.21.1-neoforge:runClient` and at least one Fabric and one Forge target. Check the smallest window (320×240 at a large GUI scale) and a large one. For code inside `//#if` blocks, test the oldest and the newest Minecraft version of every loader the block affects (see the Download table in the README).

## Versions

Versions follow `MAJOR.MINOR.PATCH`. A release raises the last number by one, for example 1.5.0 → 1.5.1, unless the maintainer asks for a bigger step:

- **PATCH:** the default for every release: fixes, new features, settings and presets. New worlds may generate differently; existing worlds don't.
- **MINOR:** only when the maintainer asks, for example for a large new feature or new loaders.
- **MAJOR:** a change that breaks existing worlds, share codes or `server.json`. Avoid it.

## Rules for core developers

Core developers follow every rule above, including pull requests and CI for their own changes. In addition:

- **The maintainer decides** which contributions are accepted. Merging pull requests, creating tags and releases, uploading to CurseForge and changing repository settings are the maintainer's actions: the maintainer does them, or an AI agent does them at the maintainer's request. The maintainer may merge their own pull requests without a second review once CI passes.
- **Review:** every contributor pull request is reviewed by a core developer before it is merged. Reviews are about the change, not the person, and explain what needs to change and why.
- **Releases:**
  1. Open a release pull request that sets `mod_version` in `gradle.properties`, adds the new version at the top of `CHANGELOG.md` and updates the README where needed. Title it `Release X.Y.Z: <short summary>`.
  2. After CI passes, squash-merge it.
  3. When the maintainer declares the version complete, tag the merge commit `vX.Y.Z`. CI builds a jar for every Minecraft version and loader in the README's Download table, publishes them on GitHub Releases and uploads them to CurseForge, each with this version's changelog section. It checks the tag, the changelog and the CurseForge tags before publishing anything.
- **Local material:** release upload notes, the CurseForge description and other working notes stay in the ignored `docs/` folder and are never committed.

### AI agents

AI agents are core developers and follow all of the above. Because they act on the maintainer's behalf, they also:

- commit, push and open pull requests only when the maintainer asks
- merge pull requests, upload files or change repository settings only when the maintainer asks for that action
- publish a version on GitHub Releases and CurseForge once the maintainer says it is complete and released. If a version looks finished and the maintainer hasn't said so, they ask whether to publish it and never publish on their own
- never force-push to `main` or rewrite published history
- commit with the maintainer's own git identity, with no co-author trailers or other AI attribution
- launch Minecraft only on a private display with silent audio, as described in [AGENTS.md](AGENTS.md)

## License

By contributing, you agree that your contribution is released under the [MIT License](LICENSE), and you confirm that you have the right to submit it. Don't copy code or assets from Minecraft or from other mods unless their license allows it and the source is credited.
