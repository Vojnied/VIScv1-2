package cz.vsb.fei.jat.repository;

import java.util.function.Supplier;

public interface TransactionManager {

    <T> T inTransaction(Supplier<T> work);

    void inTransaction(Runnable work);
}
