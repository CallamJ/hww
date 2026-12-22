package dev.cjomaa.hww.commands;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static dev.cjomaa.hww.commands.Commands.*;
import static org.junit.jupiter.api.Assertions.*;

class SchedulerAndGroupsTest {
    @Test
    void sequenceCancelAllInStartDoesNotRunSubsequentStepsOrDoubleEnd() {
        Scheduler scheduler = new Scheduler();
        List<String> events = new ArrayList<>();
        Command seq = sequence(
                Command.build()
                        .onStart(() -> events.add("step0:start"))
                        .doneWhen(() -> true)
                        .onEnd(interrupted -> events.add("step0:end:" + interrupted)),
                Command.build()
                        .onStart(() -> {
                            events.add("step1:start");
                            scheduler.cancelAll();
                        })
                        .onUpdate(() -> events.add("step1:update"))
                        .doneWhen(() -> true)
                        .onEnd(interrupted -> events.add("step1:end:" + interrupted)),
                Command.build()
                        .onStart(() -> events.add("step2:start"))
                        .doneWhen(() -> true));

        scheduler.schedule(seq);
        scheduler.update();

        assertEquals(Arrays.asList("step0:start", "step0:end:false", "step1:start", "step1:end:true"), events);
        assertFalse(scheduler.isRunning(seq));
    }

    @Test
    void requirementFreeWaitCommandDoesNotStartDuplicateConcurrentRun() {
        Scheduler scheduler = new Scheduler();
        AtomicInteger starts = new AtomicInteger();
        AtomicInteger updates = new AtomicInteger();
        AtomicBoolean finish = new AtomicBoolean();
        Command cmd = Command.build()
                .onStart(starts::incrementAndGet)
                .onUpdate(updates::incrementAndGet)
                .doneWhen(finish::get)
                .ifBusy(IfBusy.WAIT);

        scheduler.schedule(cmd);
        scheduler.update();
        assertEquals(1, starts.get());
        assertEquals(1, updates.get());

        scheduler.schedule(cmd);
        scheduler.update();
        assertEquals(1, starts.get());
        assertEquals(2, updates.get());

        finish.set(true);
        scheduler.update();
        assertEquals(1, starts.get());
        assertEquals(3, updates.get());

        finish.set(false);
        scheduler.update();
        assertEquals(2, starts.get());
    }

    @Test
    void cancelFromAChildEndsEachConcurrentChildOnce() {
        for (String kind : Arrays.asList("parallel", "race", "deadline")) {
            Scheduler scheduler = new Scheduler();
            List<String> events = new ArrayList<>();
            Command canceling = Command.build()
                    .onUpdate(scheduler::cancelAll)
                    .doneWhen(() -> true)
                    .onEnd(interrupted -> events.add("canceling:" + interrupted));
            Command other = Command.build()
                    .onUpdate(() -> events.add("other:update"))
                    .onEnd(interrupted -> events.add("other:" + interrupted));
            Command group = kind.equals("parallel") ? parallel(canceling, other)
                    : kind.equals("race") ? race(canceling, other) : deadline(canceling, other);

            scheduler.schedule(group);
            scheduler.update();
            scheduler.update();

            assertEquals(Arrays.asList("canceling:true", "other:true"), events, kind);
            assertFalse(scheduler.isRunning(group), kind);
        }
    }

    @Test
    void cancelWhileAConcurrentGroupStartsLeavesLaterChildrenUnstarted() {
        Scheduler scheduler = new Scheduler();
        List<String> events = new ArrayList<>();
        scheduler.schedule(parallel(
                Command.build()
                        .onStart(scheduler::cancelAll)
                        .onEnd(interrupted -> events.add("first:" + interrupted)),
                Command.build()
                        .onStart(() -> events.add("second:start"))
                        .onEnd(interrupted -> events.add("second:" + interrupted))));
        scheduler.update();

        assertEquals(Collections.singletonList("first:true"), events);
    }

    @Test
    void deadlineInterruptsUnfinishedChildrenAndCanRunAgain() {
        Scheduler scheduler = new Scheduler();
        AtomicBoolean done = new AtomicBoolean();
        List<String> events = new ArrayList<>();
        Command group = deadline(
                Command.build().doneWhen(done::get).onEnd(interrupted -> events.add("deadline:" + interrupted)),
                Command.build().doneWhen(() -> true).onEnd(interrupted -> events.add("short:" + interrupted)),
                Command.build().onEnd(interrupted -> events.add("long:" + interrupted)));

        for (int run = 0; run < 2; run++) {
            done.set(false);
            events.clear();
            scheduler.schedule(group);
            scheduler.update();
            assertEquals(Collections.singletonList("short:false"), events);
            assertTrue(scheduler.isRunning(group));

            done.set(true);
            scheduler.update();
            assertEquals(Arrays.asList("short:false", "deadline:false", "long:true"), events);
            assertFalse(scheduler.isRunning(group));
        }
    }

    @Test
    void repeatRunsOncePerLoopAndStopsAfterItsCount() {
        Scheduler scheduler = new Scheduler();
        AtomicInteger starts = new AtomicInteger();
        Command rep = repeat(Command.build().onStart(starts::incrementAndGet).doneWhen(() -> true), 3);

        scheduler.schedule(rep);
        for (int loop = 1; loop <= 5; loop++) {
            scheduler.update();
            assertEquals(Math.min(loop, 3), starts.get());
        }
        assertFalse(scheduler.isRunning(rep));
    }
}
