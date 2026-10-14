package cz.vsb.fei.jat.database;

public class GlobalConnector {

    private static IDataConnection connection;

    public static void setConnection(IDataConnection connection) {
        GlobalConnector.connection = connection;
    }

    public static IDataConnection getConnection() {
        if (connection == null) {
            throw new IllegalStateException(
                    "GlobalConnector has not been initialized."
            );
        }

        return connection;
    }
}
