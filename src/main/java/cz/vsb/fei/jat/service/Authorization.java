package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.AccessDeniedException;
import cz.vsb.fei.jat.domain.User;

/**
 * Small shared role/ownership checks. The presentation layer never decides
 * access on its own; services call these helpers before returning scoped data
 * or performing a mutation.
 */
final class Authorization {

    private Authorization() {
    }

    static void requireAdmin(User actor, String action) {
        if (actor == null || !actor.isAdmin()) {
            throw new AccessDeniedException("Only an administrator can " + action);
        }
    }

    static void requireSelfOrAdmin(User actor, int customerId, String message) {
        if (actor == null
                || (!actor.isAdmin()
                && (actor.customerId() == null || actor.customerId() != customerId))) {
            throw new AccessDeniedException(message);
        }
    }
}
