package cz.vsb.fei.jat.infrastructure.sql;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.infrastructure.sql.mapper.UserMapper;
import cz.vsb.fei.jat.repository.UserRepository;

import java.util.List;
import java.util.Optional;

public class UserSqlRepository implements UserRepository {

    private static final String SELECT =
            "SELECT user_id AS u_id, username AS u_username, password AS u_password, "
                    + "user_role AS u_user_role, customer_id AS u_customer_id, "
                    + "employee_id AS u_employee_id "
                    + "FROM dbo.AppUser";

    private final Jdbc jdbc;
    private final IdentityMap identityMap;

    public UserSqlRepository(Jdbc jdbc, IdentityMap identityMap) {
        this.jdbc = jdbc;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<User> findById(int id) {
        User known = identityMap.get(User.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return jdbc.query(SELECT + " WHERE user_id = ?", new Object[]{id},
                        rs -> UserMapper.map(rs, "u_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbc.query(SELECT + " WHERE username = ?", new Object[]{username},
                        rs -> UserMapper.map(rs, "u_", identityMap))
                .stream()
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        return jdbc.query(SELECT + " ORDER BY user_id", new Object[0],
                rs -> UserMapper.map(rs, "u_", identityMap));
    }

    @Override
    public User insert(User user) {
        int id = jdbc.insertReturningKey(
                "INSERT INTO dbo.AppUser (username, password, user_role, customer_id, employee_id) "
                        + "VALUES (?, ?, ?, ?, ?)",
                new Object[]{user.username(), user.password(), user.role().dbValue(),
                        user.customerId(), user.employeeId()});
        return identityMap.register(User.class, id, user.withId(id));
    }

    @Override
    public void updatePassword(int userId, String password) {
        int rows = jdbc.update("UPDATE dbo.AppUser SET password = ? WHERE user_id = ?",
                new Object[]{password, userId});
        if (rows == 0) {
            throw new NotFoundException("User " + userId + " does not exist");
        }
        identityMap.remove(User.class, userId);
    }
}
