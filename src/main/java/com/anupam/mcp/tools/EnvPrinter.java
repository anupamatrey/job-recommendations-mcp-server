package com.anupam.mcp.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.Map;

/**
 * Diagnostic tool to print selected environment/JVM details to the application log and return them to caller.
 * Call from Claude Desktop with tool name "print_env".
 */
@Component
public class EnvPrinter {
    private static final Logger log = LoggerFactory.getLogger(EnvPrinter.class);

    @Tool(name = "print_env", description = "Print and return runtime environment variables and process info (masked keys)")
    public Map<String, Object> printEnv() {
        String marker = "ENV-DIAG"; // look for this marker in logs

        String user = System.getProperty("user.name");
        String cwd = new File(".").getAbsolutePath();
        String jvm = ManagementFactory.getRuntimeMXBean().getName();

        String llmModel = System.getenv("LLM_MODEL");
        String llmApiUrl = System.getenv("LLM_API_URL");
        String llmApiKey = System.getenv("LLM_API_KEY");
        boolean hasKey = llmApiKey != null && !llmApiKey.isBlank();
        String maskedKey = hasKey ? ("****" + (llmApiKey.length() > 4 ? llmApiKey.substring(llmApiKey.length() - 4) : llmApiKey)) : "(none)";

        Map<String, Object> info = new HashMap<>();
        info.put("user", user);
        info.put("cwd", cwd);
        info.put("jvm", jvm);
        info.put("LLM_MODEL", llmModel == null ? "(not set)" : llmModel);
        info.put("LLM_API_URL", llmApiUrl == null ? "(not set)" : llmApiUrl);
        info.put("LLM_API_KEY_masked", maskedKey);

        // Log at INFO so it appears in the server log stream; include a clear marker so you can grep for it easily
        log.info("{}: user={}, cwd={}, jvm={}, LLM_MODEL={}, LLM_API_URL={}, LLM_API_KEY_masked={}",
                marker, user, cwd, jvm, info.get("LLM_MODEL"), info.get("LLM_API_URL"), maskedKey);

        return info;
    }
}

