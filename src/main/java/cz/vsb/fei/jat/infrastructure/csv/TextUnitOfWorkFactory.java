package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.nio.file.Path;

/**
 * Creates text (CSV) units of work. Nothing is opened per unit; shared state
 * lives inside the unit (the pending-append buffer), so units are cheap.
 */
public class TextUnitOfWorkFactory implements UnitOfWorkFactory {

    private final Path csvDir;

    public TextUnitOfWorkFactory(Path csvDir) {
        this.csvDir = csvDir;
    }

    @Override
    public UnitOfWork createUnit() {
        return new TextUnitOfWork(csvDir);
    }
}
