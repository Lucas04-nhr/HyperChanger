// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr

package top.lucas04.hyperchanger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Map;
import org.junit.Test;
import top.lucas04.hyperchanger.Troubleshooting.Facts;
import top.lucas04.hyperchanger.Troubleshooting.State;
import top.lucas04.hyperchanger.Troubleshooting.Step;

public class TroubleshootingTest {
    private static Facts working() {
        Facts facts = new Facts();
        facts.hyperOs = true;
        facts.moduleActive = true;
        facts.appsInScope = true;
        facts.hooksCurrent = true;
        return facts;
    }

    private static Step next(Facts facts) {
        return Troubleshooting.nextProblem(Troubleshooting.evaluate(facts));
    }

    @Test
    public void nothingToDoWhenEverythingWorks() {
        assertNull(next(working()));
    }

    @Test
    public void scopeAndHooksWaitForTheModule() {
        Facts facts = working();
        facts.moduleActive = false;
        Map<Step, State> states = Troubleshooting.evaluate(facts);
        assertEquals(State.BLOCKED, states.get(Step.APP_SCOPE));
        assertEquals(State.BLOCKED, states.get(Step.HOOKS));
        assertEquals(Step.MODULE, Troubleshooting.nextProblem(states));
    }

    @Test
    public void hooksWaitForTheScope() {
        Facts facts = working();
        facts.appsInScope = false;
        facts.hooksCurrent = false;
        assertEquals(State.BLOCKED, Troubleshooting.evaluate(facts).get(Step.HOOKS));
        assertEquals(Step.APP_SCOPE, next(facts));
        facts.appsInScope = true;
        assertEquals(Step.HOOKS, next(facts));
    }

    @Test
    public void anotherSystemIsTheFirstProblem() {
        Facts facts = working();
        facts.hyperOs = false;
        facts.moduleActive = false;
        assertEquals(Step.SYSTEM, next(facts));
    }
}
