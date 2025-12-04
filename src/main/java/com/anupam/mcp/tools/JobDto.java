package com.anupam.mcp.tools;

import java.util.Map;

public record JobDto(String id, String title, String company, String location, String description, Map<String,Object> metadata) {}
