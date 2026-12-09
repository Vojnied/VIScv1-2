package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.repository.UnitOfWork;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.nio.file.Path;

//Creates CSV units of work over one data folder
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
