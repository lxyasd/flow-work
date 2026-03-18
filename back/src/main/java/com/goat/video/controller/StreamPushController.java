package com.goat.video.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/rtsp/push")
@CrossOrigin(origins = "*")
public class StreamPushController {

    // Store running processes: targetUrl -> Process
    private static final Map<String, Process> tasks = new ConcurrentHashMap<>();

    @PostMapping("/start")
    public ResponseEntity<?> start(@RequestBody Map<String, String> payload) {
        String source = payload.get("source");
        String target = payload.get("target");

        if (source == null || target == null || source.isBlank() || target.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "Source and target are required"));
        }

        if (tasks.containsKey(target)) {
            Process p = tasks.get(target);
            if (p.isAlive()) {
                return ResponseEntity.ok(Map.of("code", 200, "message", "Task already running for this target"));
            } else {
                tasks.remove(target);
            }
        }

        try {
            // Build ffmpeg command
            // -re: read input at native frame rate
            // -stream_loop -1: loop input indefinitely (optional, good for files)
            // -i source: input
            // -c copy: copy streams without re-encoding (efficient)
            // -f rtsp: output format
            // -rtsp_transport tcp: Force TCP for better stability
            // target: output url
            
            // Note: If source is an RTSP stream itself, -stream_loop -1 might not be needed or ignored, 
            // but it's crucial for file looping.
            
            ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg",
                "-re",
                "-stream_loop", "-1",
                "-i", source,
                "-c", "copy",
                "-f", "rtsp",
                "-rtsp_transport", "tcp",
                target
            );
            
            pb.redirectErrorStream(true); // Merge stdout and stderr
            Process process = pb.start();

            // Asynchronously read output to prevent buffer blocking
            new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        // Optional: Log ffmpeg output
                        // System.out.println("[FFmpeg " + target + "]: " + line);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();

            tasks.put(target, process);
            return ResponseEntity.ok(Map.of("code", 200, "message", "Push started"));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("code", 500, "message", "Failed to start ffmpeg: " + e.getMessage()));
        }
    }

    @PostMapping("/stop")
    public ResponseEntity<?> stop(@RequestBody Map<String, String> payload) {
        String target = payload.get("target");
        if (target == null || target.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("code", 400, "message", "Target is required"));
        }

        Process process = tasks.remove(target);
        if (process != null) {
            if (process.isAlive()) {
                process.destroy(); // Try graceful termination
                // process.destroyForcibly(); // If needed
            }
            return ResponseEntity.ok(Map.of("code", 200, "message", "Push stopped"));
        } else {
            return ResponseEntity.ok(Map.of("code", 200, "message", "No task found for this target"));
        }
    }
    
    @GetMapping("/list")
    public ResponseEntity<?> list() {
        return ResponseEntity.ok(Map.of("code", 200, "tasks", tasks.keySet()));
    }
}
