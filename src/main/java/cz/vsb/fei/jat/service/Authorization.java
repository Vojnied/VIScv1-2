package cz.vsb.fei.jat.service;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.AccessDeniedException;

//Role and ownership checks shared by the services
final class Authorization {

    private Authorization() {
    }

    //Allows only an administrator
    static void requireAdmin(User actor, String action) {
        if (actor == null || !actor.isAdmin()) {
            throw new AccessDeniedException("Only an administrator can " + action);
        }
    }

    //Allows an administrator or the customer the data belongs to
    static void requireSelfOrAdmin(User actor, int customerId, String message) {
        if (actor == null
                || (!actor.isAdmin()
                && (actor.customerId() == null || actor.customerId() != customerId))) {
            throw new AccessDeniedException(message);
        }
    }
}
