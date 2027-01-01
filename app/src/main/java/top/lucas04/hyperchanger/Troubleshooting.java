// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Lucas04-nhr
// Adapted from Troubleshooting.java of Hyper eSIM.

package top.lucas04.hyperchanger;

import java.util.EnumMap;
import java.util.Map;

/**
 * The checks of the troubleshooting page, in the order in which to fix them. No Android imports, so
 * the JVM unit tests cover it.
 */
final class Troubleshooting {
    enum Step { SYSTEM, MODULE, APP_SCOPE, HOOKS }

    enum State {
        OK,
        FAILED,
        /** Depends on an earlier step that has to be fixed first. */
        BLOCKED
    }

    /** What is known about the phone. */
    static final class Facts {
        /** The hooks only run on HyperOS. */
        boolean hyperOs;
        boolean moduleActive;
        /** Whether the scope is readable and has no unexpected apps. */
        boolean appsInScope;
        /** Whether running targets were read without stale or failed entries. */
        boolean hooksCurrent;
    }

    private Troubleshooting() {}

    static Map<Step, State> evaluate(Facts facts) {
        Map<Step, State> out = new EnumMap<>(Step.class);
        out.put(Step.SYSTEM, state(facts.hyperOs));
        out.put(Step.MODULE, state(facts.moduleActive));
        out.put(Step.APP_SCOPE, facts.moduleActive ? state(facts.appsInScope) : State.BLOCKED);
        out.put(Step.HOOKS, facts.moduleActive && facts.appsInScope ? state(facts.hooksCurrent) : State.BLOCKED);
        return out;
    }

    /** The step to fix next, or null. */
    static Step nextProblem(Map<Step, State> states) {
        for (Map.Entry<Step, State> entry : states.entrySet()) {
            if (entry.getValue() == State.FAILED) return entry.getKey();
        }
        return null;
    }

    private static State state(boolean ok) {
        return ok ? State.OK : State.FAILED;
    }
}
