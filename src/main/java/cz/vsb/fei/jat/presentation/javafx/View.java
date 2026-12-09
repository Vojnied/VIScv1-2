package cz.vsb.fei.jat.presentation.javafx;

import javafx.scene.Node;

//One page of the main window
interface View {

    Node pane();

    void refresh();

    void setOnChange(Runnable listener);
}
