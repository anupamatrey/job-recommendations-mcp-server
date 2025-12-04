package com.anupam.mcp.util;

import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonUtils {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static Map<String, Object> parseJsonToMap(String json) throws Exception {
        return MAPPER.readValue(json, Map.class);
    }
}

