package cz.vsb.fei.jat.database;

import cz.vsb.fei.jat.dao.IItemDao;

public interface IDataConnection {

    IItemDao createItemDao();
}
