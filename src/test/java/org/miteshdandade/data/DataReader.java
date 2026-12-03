package org.miteshdandade.data;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.FileUtils;
import org.miteshdandade.resources.ConfigReader;
public class DataReader {

    /**
     * Reads a JSON array file into a list of key-value maps.
     */
    public static List<HashMap<String, String>> getJsonDataToMap(String filePath) throws IOException {
        String jsonContent = FileUtils.readFileToString(new File(filePath), StandardCharsets.UTF_8);
        ObjectMapper mapper = new ObjectMapper();
        List<HashMap<String, String>> data = mapper.readValue(jsonContent, new TypeReference<List<HashMap<String, String>>>() {
        });
        for (HashMap<String, String> entry : data) {
            entry.replaceAll((k, v) -> ConfigReader.resolvePlaceholders(v));
        }
        return data;
    }

    public List<HashMap<String, String>> getJsonDataToMap() throws IOException {
        String defaultPath = Paths.get(
                System.getProperty("user.dir"),
                "src", "test", "java", "org", "miteshdandade", "data", "PurchaseOrder.json"
        ).toString();
        return getJsonDataToMap(defaultPath);
    }
}
