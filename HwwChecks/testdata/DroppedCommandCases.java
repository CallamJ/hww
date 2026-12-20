/*
 * Test cases for HWW's "command made but never run" check, in both its forms: the build check in
 * HwwChecks and the lint rule in HwwLint. This file is NOT part of any build, and most of it is
 * deliberately wrong: don't copy from it.
 *
 * To use it after changing either check:
 *   1. Copy this file to TeamCode/src/main/java/org/firstinspires/ftc/teamcode/checkcases/.
 *   2. Build check: run gradlew :TeamCode:compileDebugJavaWithJavac. It must fail with one
 *      "makes a command, but nothing runs it" error on every line marked EXPECT below, once each,
 *      and on no other line. Leave UsedBeforeInitCases.java out of the folder for this step: its
 *      errors stop the compiler before this check gets its turn. The lint step can take both.
 *   3. Lint rule: comment out the annotationProcessor line in TeamCode/build.gradle (lint needs the
 *      code to compile), run gradlew :TeamCode:lintDebug, and look for HwwDroppedCommand in
 *      TeamCode/build/reports/lint-results-debug.txt: again every EXPECT line and no other.
 *   4. Delete the copy and put the annotationProcessor line back.
 */
package org.firstinspires.ftc.teamcode.checkcases;

import dev.cjomaa.hww.commands.Action;
import dev.cjomaa.hww.commands.Command;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static dev.cjomaa.hww.commands.Commands.*;

public class DroppedCommandCases {
    static class Lift {
        Command moveTo(double inches) { return Command.NONE; }
        Command home() { return Command.NONE; }
        void stop() { }
        boolean tryGrab() { return true; }
        static Command park() { return Command.NONE; }
        <T extends Command> T pick(T command) { return command; }
        Action wave() { return this::stop; }
    }

    static class Wave implements Command {
        @Override public void start() { }
        @Override public boolean isDone() { return true; }
    }

    static class WaveWithConstructor implements Command {
        WaveWithConstructor() { }
        @Override public void start() { }
        @Override public boolean isDone() { return true; }
    }

    Lift lift = new Lift();
    Command stored;

    Command inSequence = sequence(() -> lift.moveTo(28), lift::stop);                 // EXPECT
    Command inRun = run(() -> lift.moveTo(28));                                   // EXPECT
    Command inRepeat = repeat(lift::home);                                            // EXPECT
    Command inBuilder = Command.build().onStart(() -> lift.moveTo(28));               // EXPECT
    Command staticReference = sequence(Lift::park, waitSeconds(1));                   // EXPECT
    Command constructorReference = sequence(Wave::new);                               // EXPECT
    Command writtenConstructor = sequence(WaveWithConstructor::new);                  // EXPECT
    Action asAnAction = () -> new Wave();                                             // EXPECT
    Action makesAnAction = () -> lift.wave();                                         // EXPECT
    Runnable asARunnable = () -> lift.moveTo(1).withTimeout(2);                       // EXPECT
    Command inEither = either(() -> lift.tryGrab(), () -> lift.home(), lift.home());  // EXPECT, once (the second lambda)
    Command generic = sequence(() -> lift.pick(Command.NONE));                        // EXPECT
    Command inner = sequence(() -> { Runnable later = () -> lift.home(); later.run(); });   // EXPECT, once (the inner lambda)
    Command viaThis = sequence(this::makeOne);                                        // EXPECT
    Command longOne = sequence(() -> lift.moveTo(28).withTimeout(2).then(lift.home()).then(lift.home()).withTimeout(9));   // EXPECT

    Command makeOne() { return lift.home(); }

    Command fineSteps = sequence(lift.moveTo(28), lift::stop, () -> lift.stop());     // fine: code that does the work
    Command fineBoolean = repeat(() -> lift.tryGrab());                               // fine: not a command
    Command fineDeferred = defer(() -> lift.moveTo(28));                              // fine: defer runs what it's given
    Supplier<Command> fineSupplier = lift::home;                                      // fine: a supplier hands it on
    Command supplierCall = sequence(() -> fineSupplier.get());                        // EXPECT
    Command supplierReference = sequence(fineSupplier::get);                          // EXPECT
    Runnable supplierRunnable = fineSupplier::get;                                    // EXPECT
    Supplier<? extends Command> wildcard = fineSupplier;
    Command wildcardReference = sequence(wildcard::get);                             // EXPECT
    Command wildcardLambda = sequence(() -> wildcard.get());                         // EXPECT
    Supplier<? super Command> lower = fineSupplier;
    Command fineLower = sequence(lower::get);
    <T extends Supplier<Command>> void bounded(T factory) {
        Command fromBound = sequence(factory::get);                                  // EXPECT
    }
    interface Home extends Supplier<Command> { }
    Home home = lift::home;
    Command inheritedReference = sequence(home::get);                                 // EXPECT
    Command fineDirect = sequence(fineSupplier.get());
    Command fineDefer = defer(fineSupplier);
    Supplier<Boolean> flag = lift::tryGrab;
    Command fineOther = sequence(flag::get);
    BooleanSupplier fineCondition = () -> lift.tryGrab();                             // fine
    Command fineKept = sequence(() -> stored = lift.moveTo(28));                      // fine: kept, not thrown away
    Command fineBlock = run(() -> { stored = lift.home(); });                     // fine
    Command notChecked = run(() -> { lift.moveTo(28); });                         // not reported: only a lambda that is nothing but the call is checked

    @SuppressWarnings("HwwDroppedCommand")
    Command suppressed = sequence(() -> lift.home());                                 // fine: turned off on the field

    @SuppressWarnings("HwwDroppedCommand")
    static class SuppressedClass {
        Lift lift = new Lift();
        Command dropped = sequence(() -> lift.home());                                // fine: turned off on the class
    }

    static class Nested {
        Lift lift = new Lift();
        Command dropped = sequence(() -> lift.home());                                // EXPECT, once
        void method() {
            Runnable local = lift::home;                                              // EXPECT
            new Object() { Command anonymous = sequence(() -> lift.home()); };        // EXPECT, once
        }
    }
}
