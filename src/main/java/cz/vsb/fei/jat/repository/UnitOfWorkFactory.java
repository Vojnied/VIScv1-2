package cz.vsb.fei.jat.repository;

/**
 * Creates units of work. The application knows only this interface; the
 * concrete SQL or text factory is selected once at composition time.
 */
public interface UnitOfWorkFactory {

    UnitOfWork createUnit();
}
