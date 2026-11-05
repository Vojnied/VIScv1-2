package cz.vsb.fei.jat.infrastructure;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.csv.CsvRepositoryFactory;
import cz.vsb.fei.jat.infrastructure.sql.SqlRepositoryFactory;
import cz.vsb.fei.jat.repository.RepositoryFactory;

/**
 * The only place that decides which concrete storage implementation is used.
 */
public final class RepositoryFactories {

    private RepositoryFactories() {
    }

    public static RepositoryFactory create(AppConfig config) {
        return switch (config.storage()) {
            case SQL -> new SqlRepositoryFactory(config);
            case CSV -> new CsvRepositoryFactory(config);
        };
    }
}
