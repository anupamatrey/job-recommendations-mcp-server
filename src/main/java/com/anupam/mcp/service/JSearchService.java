package com.anupam.mcp.service;

import com.anupam.mcp.tools.JobDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class JSearchService {

    @Value("${jsearch.api.key}")
    private String apiKey;

    @Value("${jsearch.api.host:jsearch.p.rapidapi.com}")
    private String apiHost;

    private final RestTemplate restTemplate = new RestTemplate();

    public List<JobDto> searchJobs(String query, int numPages) {
        String url = "https://jsearch.p.rapidapi.com/search?query=" + query + "&num_pages=" + numPages;

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RapidAPI-Key", apiKey);
        headers.set("X-RapidAPI-Host", apiHost);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return parseJobsFromResponse(response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch jobs from JSearch API", e);
        }
    }

    private List<JobDto> parseJobsFromResponse(Map<String, Object> responseBody) {
        List<JobDto> jobs = new ArrayList<>();
        if (responseBody == null || !responseBody.containsKey("data")) {
            return jobs;
        }

        List<Map<String, Object>> data = (List<Map<String, Object>>) responseBody.get("data");
        for (Map<String, Object> jobData : data) {
            String id = String.valueOf(jobData.get("job_id"));
            String title = (String) jobData.get("job_title");
            String company = (String) jobData.get("employer_name");
            String location = (String) jobData.get("job_city") + ", " + jobData.get("job_state");
            String description = (String) jobData.get("job_description");

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("job_employment_type", jobData.get("job_employment_type"));
            metadata.put("job_apply_link", jobData.get("job_apply_link"));
            metadata.put("sponsors_visa", jobData.get("job_is_remote"));

            jobs.add(new JobDto(id, title, company, location, description, metadata));
        }
        return jobs;
    }
}
