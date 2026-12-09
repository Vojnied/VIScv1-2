package cz.vsb.fei.jat.repository;

//Creates a new unit of work for each use case
public interface UnitOfWorkFactory {

    UnitOfWork createUnit();
}
