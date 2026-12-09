package cz.vsb.fei.jat.support;

import cz.vsb.fei.jat.infrastructure.csv.TextUnitOfWorkFactory;
import cz.vsb.fei.jat.repository.UnitOfWorkFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class CsvFixture {

    private CsvFixture() {
    }

    /**
     * Copies data/csv into the given temp directory and builds a text (CSV)
     * unit-of-work factory over the copy, so tests never touch the real sample
     * data.
     */
    public static UnitOfWorkFactory create(Path tempDir) throws IOException {
        Path source = Path.of("data", "csv");
        try (Stream<Path> files = Files.list(source)) {
            for (Path file : files.toList()) {
                Files.copy(file, tempDir.resolve(file.getFileName()));
            }
        }
        return new TextUnitOfWorkFactory(tempDir);
    }
}
