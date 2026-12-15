# Set up a team repository

Fork [HWW](https://github.com/CallamJ/hww) on GitHub and clone the fork. The team develops robot code in this repository and chooses when to merge framework updates.

## Setting up

Open a terminal in the cloned project. Add HWW as a second remote for command-line updates.

```
git remote add upstream https://github.com/CallamJ/hww.git
```

## Where your code goes

The Java paths below are relative to `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`.

| Path | Contents |
| --- | --- |
| `core/implementations/` | Team robot classes and opmodes. Add team packages for mechanisms as needed. |
| `drive/pedroPathing/Constants.java` | Robot-specific drivetrain, localization and tuning settings |
| `core/` and `commands/` | HWW lifecycle, telemetry, gamepads and command scheduling |
| `hardware/` | HWW device wrappers, mechanism controls and vendor helpers |
| `drive/`, `vision/` and `utilities/` | Drive commands, AprilTags, poses and storage |

Changes to framework files can conflict with later updates. Report shared bugs or missing features upstream so other teams receive the fix.

## AI coding tools

The root `AGENTS.md` describes HWW's conventions and updates with the framework. Put team notes in a separate `ROBOT.md` beside it. Include device names, wiring, positive directions, travel limits and calibration steps. HWW reserves that file for each team.

## Pulling in HWW updates

Commit the team's work first. Use **Sync fork** on GitHub or merge upstream from the local working branch.

```
git pull upstream master
```

## What to expect from an update

- Unmodified files receive upstream changes, including deletions.
- If both repositories changed the same lines, resolve the merge conflict. Preserve the team's names and tuning in `Constants.java` and incorporate any new configuration fields.
- [Build the app](tools.md) and resolve compilation errors before deploying. The Markdown files in `docs/` describe the HWW version in the fork.

## Documentation for your fork

The [local docs](README.md) match the version of HWW in your fork. To preview them or build a searchable offline copy, install the documentation tools from the repository root in a Python 3.11+ virtual environment.

```sh
python -m pip install -r requirements-docs.txt
```

| Command | Result |
| --- | --- |
| `zensical serve` | Preview the site locally |
| `zensical build --clean --strict` | Build the site and check for warnings |
| `python scripts/build_offline_docs.py` | Create `site/hww-docs.zip`. Extract it and open `index.html` in a browser |
