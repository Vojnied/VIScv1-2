package cz.vsb.fei.jat.presentation.javafx;

import javafx.scene.Node;

interface View {

    Node pane();

    void refresh();

    void setOnChange(Runnable listener);
}
