package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.AccessDeniedException;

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
