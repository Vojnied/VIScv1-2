package cz.vsb.fei.jat.presentation.javafx;

import javafx.scene.Node;

/**
 * One page of the application shell (catalog, customers, rentals).
 */
interface View {

    Node pane();

    /** Reloads the page from the services. */
    void refresh();

    /** Registers the callback run after this page changed data. */
    void setOnChange(Runnable listener);
}
