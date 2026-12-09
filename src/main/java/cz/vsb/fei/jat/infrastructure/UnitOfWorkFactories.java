package cz.vsb.fei.jat.infrastructure;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.csv.TextUnitOfWorkFactory;
import cz.vsb.fei.jat.infrastructure.sql.SqlUnitOfWorkFactory;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

/**
 * The only place that decides which concrete unit-of-work factory is used.
 */
public final class UnitOfWorkFactories {

    private UnitOfWorkFactories() {
    }

    public static UnitOfWorkFactory create(AppConfig config) {
        return switch (config.storage()) {
            case SQL -> new SqlUnitOfWorkFactory(config);
            case CSV, TEXT -> new TextUnitOfWorkFactory(config.csvDir());
        };
    }
}
