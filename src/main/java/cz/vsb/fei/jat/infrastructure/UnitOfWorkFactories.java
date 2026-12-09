package cz.vsb.fei.jat.infrastructure;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.csv.TextUnitOfWorkFactory;
import cz.vsb.fei.jat.infrastructure.sql.SqlUnitOfWorkFactory;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

//Chooses the SQL or CSV factory by the configuration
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
