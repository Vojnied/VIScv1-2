package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IItemDao;
import cz.vsb.fei.jat.dao.ItemTextDao;
import java.nio.file.Path;

public class TextConnection implements IDataConnection {

    @Override
    public IItemDao createItemDao() {
        return new ItemTextDao(Path.of("items.txt"));
    }
}
