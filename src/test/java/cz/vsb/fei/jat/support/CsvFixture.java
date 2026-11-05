package cz.vsb.fei.jat.support;

import cz.vsb.fei.jat.config.AppConfig;
import cz.vsb.fei.jat.infrastructure.RepositoryFactories;
import cz.vsb.fei.jat.repository.RepositoryFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.stream.Stream;

public final class CsvFixture {

    private CsvFixture() {
    }

    /**
     * Copies data/csv into the given temp directory and builds a CSV factory
     * over the copy, so tests never touch the real sample data.
     */
    public static RepositoryFactory create(Path tempDir) throws IOException {
        Path source = Path.of("data", "csv");
        try (Stream<Path> files = Files.list(source)) {
            for (Path file : files.toList()) {
                Files.copy(file, tempDir.resolve(file.getFileName()));
            }
        }
        Properties props = new Properties();
        props.setProperty("storage", "csv");
        props.setProperty("csv.dir", tempDir.toString());
        return RepositoryFactories.create(AppConfig.from(props));
    }
}
