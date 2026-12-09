# Your team's repo

HWW is a starting point that you fork. Your robot's code lives in your fork, HWW keeps improving upstream, and you pull those improvements in when you want them.

## Setting up

1. Fork HWW on GitHub and clone your fork.
2. To update from the command line later, add HWW as a second remote:

```
git remote add upstream https://github.com/CallamJ/hww.git
```

## Where your code goes

- **`core/implementations/`** is yours: your robot class and your opmodes. Add folders of your own beside it for mechanisms if you like.
- **`ROBOT.md`**, at the top of the repository, is yours too if you want one: notes about your robot. See [AI coding tools](#ai-coding-tools).
- **`drive/pedroPathing/Constants.java`** is HWW's file, but it's meant to be edited. It describes your drivetrain.
- **Leave the rest of HWW as it is.** If you change a framework file, every update that touches the same lines turns into a merge conflict. If HWW is missing something or has a bug, raise it upstream so every team gets the fix.

## AI coding tools

`AGENTS.md`, at the top of the repository, tells coding agents how to work in a repository built on HWW: which files are yours, which guide to read for what, and the rules for writing robot code. It belongs to HWW and updates with it, so leave it as it is.

Put anything about your own robot in a `ROBOT.md` next to it: what the mechanisms are, how they're wired, which way is positive, what's fragile. `AGENTS.md` tells agents to read it first. HWW never ships a `ROBOT.md`, so yours can't conflict when you update.

## Pulling in HWW updates

On GitHub, open your fork and press **Sync fork**. Or from the command line:

```
git pull upstream master
```

Then build, and fix anything the update changed.

## What to expect from an update

- Files you never touched update cleanly.
- You'll get a merge conflict where you've edited one of HWW's files and the update changed the same lines. `Constants.java` is the usual one: keep your names and tuning.
- A file that HWW deletes is deleted from your fork too, unless you've changed it.
- These guides live in `docs/` and update along with the code, so the docs in your fork always describe the version of HWW you have.
