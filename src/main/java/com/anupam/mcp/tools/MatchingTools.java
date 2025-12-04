package com.anupam.mcp.tools;

import com.anupam.mcp.service.VectorStoreService;
import com.anupam.mcp.service.EmbeddingService;
import com.anupam.mcp.service.JSearchService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


import java.util.*;

/**
 * Tool: match_resume_to_jobs
 * Input: resumeId, k, filters (locations list, visaRequired boolean)
 * Output: List of matches with score and reasons
 */
@Component
public class MatchingTools {

    @Autowired
    private VectorStoreService vectorStoreService;

    @Autowired
    private EmbeddingService embeddingService;

    @Autowired
    private JSearchService jSearchService;

    @Tool(name = "match_resume_to_jobs", description = "Return ranked job matches for a resume")
    public List<Map<String,Object>> matchResumeToJobs(String resumeId, int k, List<String> locations, Boolean visaRequired) {
        // Step 1: Fetch resume summary from vector store and create query
        String fakeText = "placeholder resume text summary for " + resumeId;
        List<Float> queryVec = embeddingService.embed(fakeText);

        // Step 2: Fetch real jobs from JSearch API based on resume summary
        String searchQuery = buildSearchQuery(fakeText, locations);
        List<JobDto> jSearchJobs = jSearchService.searchJobs(searchQuery, 1);
        
        // Step 3: Store fetched jobs in vector store for similarity matching
        for (JobDto job : jSearchJobs) {
            List<Float> jobVec = embeddingService.embed(job.title() + " " + job.description());
            vectorStoreService.upsertJob(job.id(), jobVec, job);
        }

        // Step 4: Query similar jobs from vector store
        List<JobDto> candidates = vectorStoreService.querySimilar(queryVec, k * 3);

        List<Map<String,Object>> scored = new ArrayList<>();
        for (JobDto job : candidates) {
            double simScore = 0.7; // placeholder; compute real sim via vectors in production
            double ruleScore = 0.0;
            if (locations != null && locations.contains(job.location())) ruleScore += 0.2;
            Map<String,Object> meta = job.metadata();
            if (Boolean.TRUE.equals(visaRequired)) {
                boolean sponsors = meta != null && Boolean.TRUE.equals(meta.getOrDefault("sponsors_visa", false));
                if (!sponsors) continue;
                else ruleScore += 0.2;
            }
            double finalScore = 0.8 * simScore + 0.2 * ruleScore;
            Map<String,Object> out = new HashMap<>();
            out.put("job", job);
            out.put("score", finalScore);
            out.put("reasons", List.of("semantic match", "location/visa filters"));
            scored.add(out);
        }

        scored.sort((a,b) -> Double.compare((Double)b.get("score"), (Double)a.get("score")));
        return scored.subList(0, Math.min(k, scored.size()));
    }

    private String buildSearchQuery(String resumeSummary, List<String> locations) {
        // Extract key skills/roles from resume summary (simplified)
        String query = "software engineer"; // In production, extract from resumeSummary using LLM
        if (locations != null && !locations.isEmpty()) {
            query += " in " + String.join(" or ", locations);
        }
        return query;
    }
}

