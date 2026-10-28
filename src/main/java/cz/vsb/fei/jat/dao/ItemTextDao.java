package cz.vsb.fei.jat.dao;

import cz.vsb.fei.jat.dao.entities.ItemEntity;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ItemTextDao implements IItemDao {

    private final Path file;

    @Override
    public List<ItemEntity> getAllItems() {
        try {
            return Files.readAllLines(file).stream()
                    .filter(line -> !line.isBlank())
                    .map(line -> line.split(";"))
                    .map(p -> new ItemEntity(
                            Integer.parseInt(p[0]),
                            p[1],
                            p[2],
                            new BigDecimal(p[3]),
                            p.length > 4 ? Integer.parseInt(p[4]) : 0))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            throw new DataAccessException("Unable to read " + file, e);
        }
    }

    @Override
    public int createItem(ItemEntity item) {
        throw new UnsupportedOperationException("Text storage does not support creating items.");
    }
}
