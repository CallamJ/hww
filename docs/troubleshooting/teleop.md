# Teleop after autonomous

## Teleop skipped the handoff

Check [restoredFromAuto()](../between-opmodes.md#verify-the-restore-at-init) in `onInitialize()`. The [hub log](../tools.md#reading-the-log) records the reason under `Handoff`. For `different handoff`, return the same shared field from both opmodes. Calling `build()` twice makes two different configurations. Even an aborted INIT uses up the previous auto's handoff unless the [policy](../guides/match-policy.md) returned `KEEP`. For `discarded, policy failed`, check the exception or missing return value. Every policy must return a decision.

## A mechanism's position is wrong in teleop

[Software zeros](../concepts/encoder-zeros.md) last for one opmode. If a [handoff](../between-opmodes.md#share-the-configuration) restored the position, check for another reset in `onInitialize()` or movement between runs.

## A mechanism drops when teleop starts

A new opmode's controls have no target until you set one. See [Nothing is held at first](../guides/match-values.md#nothing-is-held-at-first).

## The second run of an opmode behaves differently from the first

Check for `static` fields, retained hub counts and [state carried between opmodes](../concepts/state-lifetime.md#what-carries-over).

[All troubleshooting topics](../troubleshooting.md)
