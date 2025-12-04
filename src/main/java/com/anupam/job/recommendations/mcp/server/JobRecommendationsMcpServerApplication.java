package com.anupam.job.recommendations.mcp.server;

import com.anupam.mcp.tools.EnvPrinter;
import com.anupam.mcp.tools.LlmDiagnostics;
import com.anupam.mcp.tools.MatchingTools;
import com.anupam.mcp.tools.ResumeTools;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import java.util.ArrayList;
import java.util.List;

@SpringBootApplication
@ComponentScan(basePackages = {"com.anupam.job.recommendations.mcp.server", "com.anupam.mcp"})
public class JobRecommendationsMcpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobRecommendationsMcpServerApplication.class, args);
    }

    @Bean
    public List<ToolCallback> toolCallbacks(CourseService courseService, ResumeTools resumeTools, MatchingTools matchingTools, LlmDiagnostics llmDiagnostics, EnvPrinter envPrinter) {
        List<ToolCallback> callbacks = new ArrayList<>();
        callbacks.addAll(List.of(ToolCallbacks.from(envPrinter)));
        callbacks.addAll(List.of(ToolCallbacks.from(courseService)));
        callbacks.addAll(List.of(ToolCallbacks.from(resumeTools)));
        callbacks.addAll(List.of(ToolCallbacks.from(matchingTools)));
        // Register diagnostics and env-printing tools so Claude can call them
        //callbacks.addAll(List.of(ToolCallbacks.from(llmDiagnostics)));

        return callbacks;
    }

}
