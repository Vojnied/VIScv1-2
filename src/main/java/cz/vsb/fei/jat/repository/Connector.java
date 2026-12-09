package cz.vsb.fei.jat.repository;

/**
 * One connection/context of a unit of work. Generic on purpose: the SQL
 * implementation wraps a JDBC Connection, the text (CSV) implementation has no
 * platform connection. The unit is responsible for closing it.
 */
public interface Connector {

    Object connection();

    void close();
}
