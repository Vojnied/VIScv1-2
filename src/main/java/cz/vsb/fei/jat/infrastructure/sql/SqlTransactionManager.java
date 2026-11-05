package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.repository.TransactionManager;

import java.util.function.Supplier;

public class SqlTransactionManager implements TransactionManager {

    private final SqlConnectionProvider provider;

    public SqlTransactionManager(SqlConnectionProvider provider) {
        this.provider = provider;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        if (provider.hasTransactionConnection()) {
            return work.get();
        }
        provider.beginTransaction();
        try {
            T result = work.get();
            provider.commit();
            return result;
        } catch (RuntimeException e) {
            provider.rollback();
            throw e;
        } finally {
            provider.endTransaction();
        }
    }

    @Override
    public void inTransaction(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }
}
