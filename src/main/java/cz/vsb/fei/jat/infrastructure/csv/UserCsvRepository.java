package cz.vsb.fei.jat.infrastructure.csv;

import cz.vsb.fei.jat.domain.User;
import cz.vsb.fei.jat.domain.UserRole;
import cz.vsb.fei.jat.domain.exception.NotFoundException;
import cz.vsb.fei.jat.infrastructure.IdentityMap;
import cz.vsb.fei.jat.repository.UserRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UserCsvRepository implements UserRepository {

    private static final String TABLE = "User";

    private final TextUnitOfWork unit;
    private final IdentityMap identityMap;

    public UserCsvRepository(TextUnitOfWork unit, IdentityMap identityMap) {
        this.unit = unit;
        this.identityMap = identityMap;
    }

    @Override
    public Optional<User> findById(int id) {
        User known = identityMap.get(User.class, id);
        if (known != null) {
            return Optional.of(known);
        }
        return unit.loader().rows(TABLE).stream()
                .filter(row -> CsvLoader.integer(row, "user_id") == id)
                .findFirst()
                .map(this::map);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return unit.loader().rows(TABLE).stream()
                .filter(row -> username.equalsIgnoreCase(CsvLoader.text(row, "username")))
                .findFirst()
                .map(this::map);
    }

    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        for (Map<String, String> row : unit.loader().rows(TABLE)) {
            users.add(map(row));
        }
        return users;
    }

    @Override
    public User insert(User user) {
        int id = unit.nextId(TABLE, "user_id");
        Map<String, String> row = new LinkedHashMap<>();
        row.put("user_id", String.valueOf(id));
        row.put("username", user.username());
        row.put("password", user.password());
        row.put("role", user.role().dbValue());
        row.put("customer_id", user.customerId() == null
                ? null : String.valueOf(user.customerId()));
        row.put("employee_id", user.employeeId() == null
                ? null : String.valueOf(user.employeeId()));
        unit.stageAppend(TABLE, row);
        return identityMap.register(User.class, id, user.withId(id));
    }

    private User map(Map<String, String> row) {
        int id = CsvLoader.integer(row, "user_id");
        User known = identityMap.get(User.class, id);
        if (known != null) {
            return known;
        }
        return identityMap.register(User.class, id, new User(
                id,
                CsvLoader.required(row, "username"),
                CsvLoader.required(row, "password"),
                UserRole.fromDb(CsvLoader.required(row, "role")),
                CsvLoader.optionalInteger(row, "customer_id"),
                CsvLoader.optionalInteger(row, "employee_id")));
    }

    @Override
    public void updatePassword(int userId, String password) {
        List<Map<String, String>> rows = unit.rowsForWrite(TABLE);
        Map<String, String> row = rows.stream()
                .filter(r -> CsvLoader.integer(r, "user_id") == userId)
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        "User " + userId + " does not exist"));
        row.put("password", password);
        unit.stageReplace(TABLE, rows);
        identityMap.remove(User.class, userId);
    }
}
