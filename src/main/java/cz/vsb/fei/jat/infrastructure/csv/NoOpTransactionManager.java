package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.repository.TransactionManager;

import java.util.function.Supplier;

/**
 * CSV files have no real transactions; every operation is applied directly.
 * The interface is still honoured so services are identical for both backends.
 */
public class NoOpTransactionManager implements TransactionManager {

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }

    @Override
    public void inTransaction(Runnable work) {
        work.run();
    }
}
