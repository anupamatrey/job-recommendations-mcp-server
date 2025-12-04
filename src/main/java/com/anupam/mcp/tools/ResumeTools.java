package com.anupam.mcp.tools;

import com.anupam.mcp.service.ResumeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

/**
 * MCP-exposed tools for resume upload and summary.
 * Claude Desktop will discover these methods as tools.
 */
@Component
public class ResumeTools {
    private static final Logger log = LoggerFactory.getLogger(ResumeTools.class);

    @Autowired
    private ResumeService resumeService;

    @Tool(name = "upload_resume", description = "Upload and process a resume. Provide either filePath (for Word/DOCX file) OR resumeText (plain text). userId is required.")
    public Map<String, Object> uploadResume(String filePath, String resumeText, String userId) {
        try {
            log.info("Upload resume called with filePath: {}, hasText: {}, userId: {}", filePath, resumeText != null, userId);

            if (filePath != null && !filePath.isBlank()) {
                Path p = Paths.get(filePath);
                File f = p.toFile();
                if (!f.exists() || !f.isFile()) {
                    throw new IllegalArgumentException("File not found or not a regular file: " + filePath);
                }
                // Call service with the file path; ResumeService will extract text from the Word document
                return resumeService.handleResumeUploadAndSummarize(filePath, null, userId);
            }

            if (resumeText != null && !resumeText.isBlank()) {
                return resumeService.handleResumeUploadAndSummarize(null, resumeText, userId);
            }

            throw new IllegalArgumentException("Either filePath or resumeText must be provided");
        } catch (Exception e) {
            log.error("Failed to upload resume. FilePath: {}, Error: {}", filePath, e.getMessage(), e);
            return Map.of(
                "error", e.getMessage(),
                "errorType", e.getClass().getSimpleName(),
                "filePath", filePath != null ? filePath : "null"
            );
        }
    }

    @Tool(name = "get_resume_summary", description = "Get the summary of a previously uploaded resume by resumeId")
    public Map<String, Object> getResumeSummary(String resumeId) {
        return resumeService.getSummary(resumeId);
    }
}
