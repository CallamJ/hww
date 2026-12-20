package dev.cjomaa.hww.commands;

/**
 * Something to run: a {@link Command}, or plain code. Every method that runs things takes actions, so code can
 * go wherever a command goes.
 * <pre>{@code
 * schedule(claw::open);
 * schedule(sequence(lift.moveTo(28), claw::open, waitSeconds(0.3)));
 * setDefault(repeat(() -> turret.setTarget(angleToGoal())).requires(turret));
 * }</pre>
 * Code used as an action takes nothing and returns nothing. It runs once and the action finishes in the same
 * loop, exactly like {@link Commands#run}. To run code every loop, wrap it in {@link Commands#repeat(Action)}.
 * <p>
 * The code has to do the work itself. Code that only makes a command, such as {@code () -> lift.moveTo(28)},
 * would make it and throw it away, so HWW's build check rejects it: pass {@code lift.moveTo(28)} itself.
 * <p>
 * Code has none of a command's methods. Where a {@link Command} is needed, such as a default command, a
 * {@code Command} variable or a chained call like {@link Command#requires}, wrap the code in
 * {@link Commands#run}.
 */
@FunctionalInterface
public interface Action {
    /** Called once when the action begins. For plain code, this is the code. */
    void start();
}
