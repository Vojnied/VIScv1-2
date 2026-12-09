package cz.vsb.fei.jat.repository;

import cz.vsb.fei.jat.domain.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findById(int id);

    Optional<User> findByUsername(String username);

    List<User> findAll();

    User insert(User user);

    void updatePassword(int userId, String password);
}
