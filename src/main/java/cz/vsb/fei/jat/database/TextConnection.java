package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IItemDao;

public class TextConnection implements IDataConnection {

    @Override
    public IItemDao createItemDao() {
        return null;
    }
}
