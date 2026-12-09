package cz.vsb.fei.jat.infrastructure;

import cz.vsb.fei.jat.domain.Customer;
import cz.vsb.fei.jat.domain.Movie;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class IdentityMapTest {

    @Test
    void absentEntityReturnsNull() {
        IdentityMap identityMap = new IdentityMap();

        assertNull(identityMap.get(Customer.class, 1));
    }

    @Test
    void registerReturnsTheSameInstanceAndCachesIt() {
        IdentityMap identityMap = new IdentityMap();
        Customer customer = new Customer(1, "Jan", "Novak", null);

        assertSame(customer, identityMap.register(Customer.class, 1, customer));
        assertSame(customer, identityMap.get(Customer.class, 1));
        assertEquals(1, identityMap.size());
    }

    @Test
    void registerKeepsTheFirstInstanceForAnId() {
        IdentityMap identityMap = new IdentityMap();
        Customer first = new Customer(1, "Jan", "Novak", null);
        Customer duplicate = new Customer(1, "Other", "Value", null);

        identityMap.register(Customer.class, 1, first);
        assertSame(first, identityMap.register(Customer.class, 1, duplicate));
        assertSame(first, identityMap.get(Customer.class, 1));
        assertEquals(1, identityMap.size());
    }

    @Test
    void sameIdInDifferentTypesIsKeptApart() {
        IdentityMap identityMap = new IdentityMap();
        Customer customer = new Customer(1, "Jan", "Novak", null);
        Movie movie = new Movie(1, "The Matrix", 1999, 136);

        identityMap.register(Customer.class, 1, customer);
        identityMap.register(Movie.class, 1, movie);

        assertSame(customer, identityMap.get(Customer.class, 1));
        assertSame(movie, identityMap.get(Movie.class, 1));
        assertEquals(2, identityMap.size());
    }

    @Test
    void removeForgetsOneEntity() {
        IdentityMap identityMap = new IdentityMap();
        identityMap.register(Customer.class, 1, new Customer(1, "Jan", "Novak", null));

        identityMap.remove(Customer.class, 1);

        assertNull(identityMap.get(Customer.class, 1));
        assertEquals(0, identityMap.size());
    }

    @Test
    void removeAllForgetsOnlyTheGivenType() {
        IdentityMap identityMap = new IdentityMap();
        Movie movie = new Movie(1, "The Matrix", 1999, 136);
        identityMap.register(Customer.class, 1, new Customer(1, "Jan", "Novak", null));
        identityMap.register(Customer.class, 2, new Customer(2, "Eva", "Kralova", null));
        identityMap.register(Movie.class, 1, movie);

        identityMap.removeAll(Customer.class);

        assertNull(identityMap.get(Customer.class, 1));
        assertNull(identityMap.get(Customer.class, 2));
        assertEquals(1, identityMap.size());
        assertSame(movie, identityMap.get(Movie.class, 1));
    }
}
