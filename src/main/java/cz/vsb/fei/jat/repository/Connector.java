package cz.vsb.fei.jat.repository;

//Connection used by one unit of work
public interface Connector {

    Object connection();

    void close();
}
