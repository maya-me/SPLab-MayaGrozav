package ro.uvt.info.storyboard.regression;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class Snapshots {

    private static final Path FOLDER = Path.of("src", "test", "resources", "regression");

    private final ObjectMapper mapper;

    Snapshots(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    void check(String name, String json) throws IOException {
        String actual = format(normalize(mapper.readValue(json, Object.class)));
        Path file = FOLDER.resolve(name + ".json");
        if (Boolean.getBoolean("snapshots.record")) {
            Files.createDirectories(FOLDER);
            Files.writeString(file, actual, StandardCharsets.UTF_8);
            return;
        }
        if (!Files.exists(file)) {
            fail("Missing snapshot " + file + ", record it with: gradlew :Proj:regressionTest -PrecordSnapshots");
        }
        String expected = format(mapper.readValue(Files.readString(file, StandardCharsets.UTF_8), Object.class));
        assertEquals(expected, actual, "Response differs from snapshot " + name);
    }

    private String format(Object value) {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(value).replace("\r\n", "\n");
    }

    static Object normalize(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new TreeMap<>();
            map.forEach((key, item) -> result.put(key.toString(), normalizeField(key.toString(), item)));
            return result;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(Snapshots::normalize).toList();
        }
        return value;
    }

    private static Object normalizeField(String key, Object value) {
        if (value instanceof Number && (key.equals("id") || key.endsWith("Id"))) {
            return "<id>";
        }
        if (key.equals("error") && value instanceof String message) {
            return message.replaceAll("^(Film|Scene|Shot|Prop|Cast member|Marker|Text) \\d+", "$1 <id>");
        }
        return normalize(value);
    }
}
