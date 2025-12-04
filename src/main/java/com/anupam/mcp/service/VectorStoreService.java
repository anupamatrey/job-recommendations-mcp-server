package com.anupam.mcp.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.anupam.mcp.tools.JobDto;
import org.springframework.stereotype.Service;

/**
 * Demo vector store for POC. Use Pinecone/Qdrant/pgvector in production.
 */
@Service
public class VectorStoreService {

    // resumeId -> vector & metadata
    private final Map<String, StoredVector> resumes = new HashMap<>();
    // jobId -> vector & JobDto
    private final Map<String, StoredVector> jobs = new HashMap<>();

    public void upsertResume(String resumeId, List<Float> vector, Map<String, Object> metadata) {
        resumes.put(resumeId, new StoredVector(vector, metadata));
    }

    public void upsertJob(String jobId, List<Float> vector, JobDto job) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("job", job);
        jobs.put(jobId, new StoredVector(vector, meta));
    }

    public List<JobDto> querySimilar(List<Float> queryVector, int k) {
        // naive linear scan + cosine similarity
        return jobs.entrySet().stream()
                .map(e -> Map.entry(e.getKey(), scoreCosine(queryVector, e.getValue().vector)))
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(k)
                .map(e -> (JobDto) jobs.get(e.getKey()).metadata.get("job"))
                .collect(Collectors.toList());
    }

    private static class StoredVector {
        final List<Float> vector;
        final Map<String, Object> metadata;

        StoredVector(List<Float> vector, Map<String, Object> metadata) {
            this.vector = vector;
            this.metadata = metadata;
        }
    }

    private double scoreCosine(List<Float> a, List<Float> b) {
        if (a == null || b == null) return 0.0;
        int n = Math.min(a.size(), b.size());
        double dot = 0.0, na = 0.0, nb = 0.0;
        for (int i = 0; i < n; i++) {
            double va = a.get(i);
            double vb = b.get(i);
            dot += va * vb;
            na += va * va;
            nb += vb * vb;
        }
        if (na == 0 || nb == 0) return 0.0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }
}

