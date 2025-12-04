package com.anupam.mcp.service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Random;

import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {
    // Minimal deterministic-ish embedding stub: returns a fixed-length vector
    public List<Float> embed(String text) {
        Random r = new Random(Math.abs(text.hashCode()));
        return java.util.stream.IntStream.range(0, 8)
                .mapToObj(i -> r.nextFloat())
                .collect(Collectors.toList());
    }
}

