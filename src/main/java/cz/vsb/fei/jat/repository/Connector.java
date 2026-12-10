package cz.vsb.fei.jat.repository;

public interface Connector {

    Object connection();

    void close();
}
