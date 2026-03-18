package com.goat.rtsp;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RtspPushController {
    private final RtspPushService service = new RtspPushService();
    // Default FFmpeg path from user request
    private static final String DEFAULT_FFMPEG = "D:\\C++\\BXC_VideoAnalyzer_v1\\zlm\\ffmpeg\\ffmpeg-8.0.1-essentials_build\\bin\\ffmpeg.exe";

    @PostMapping(value = "/rtsp/push", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> push(@RequestParam String input,
                                                              @RequestParam(required = false) String output,
                                                              @RequestParam(required = false) String ffmpeg,
                                                              @RequestParam(defaultValue = "true") boolean transcode,
                                                              @RequestParam(required = false, defaultValue = "libx264") String vcodec,
                                                              @RequestParam(required = false, defaultValue = "veryfast") String preset,
                                                              @RequestParam(required = false, defaultValue = "aac") String acodec) {
        String out = output == null || output.isBlank() ? "rtsp://127.0.0.1:8554/stream" : output;
        RtspPushService.Result r = service.push(ffmpeg, input, out, transcode, vcodec, preset, acodec);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("success", String.valueOf(r.success));
        body.add("message", r.message == null ? "" : r.message);
        body.add("output", out);
        body.add("pid", String.valueOf(r.pid));
        body.add("cmd", String.join(" ", r.command));
        if (r.success) return ResponseEntity.ok(body);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @PostMapping(value = "/api/rtsp/push/start", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> startPush(@RequestBody Map<String, String> payload) {
        String source = payload.get("source");
        String target = payload.get("target");
        // Use default ffmpeg path if not provided (though frontend doesn't send it usually)
        String ffmpeg = payload.getOrDefault("ffmpeg", DEFAULT_FFMPEG);
        
        // Call service.push which now handles image logic automatically based on extension
        RtspPushService.Result r = service.push(ffmpeg, source, target, true, "libx264", "veryfast", "aac");
        
        if (r.success) {
            return ResponseEntity.ok(Map.of("code", 200, "message", "success", "data", r));
        } else {
            return ResponseEntity.ok(Map.of("code", 500, "message", r.message != null ? r.message : "Start failed"));
        }
    }

    @PostMapping(value = "/api/rtsp/push/stop", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> stopPush(@RequestBody Map<String, String> payload) {
        String target = payload.get("target");
        boolean ok = false;
        if (target != null) {
            ok = service.stopByOutput(target);
        }
        
        if (ok) {
            return ResponseEntity.ok(Map.of("code", 200, "message", "stopped"));
        } else {
             // Try stopping by PID if target not found (fallback/legacy)
             // But frontend sends target.
            return ResponseEntity.ok(Map.of("code", 500, "message", "Stop failed or not found"));
        }
    }

    @PostMapping(value = "/rtsp/push/stop", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> stop(@RequestParam long pid) {
        boolean ok = service.stop(pid);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("success", String.valueOf(ok));
        body.add("pid", String.valueOf(pid));
        return ok ? ResponseEntity.ok(body) : ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @PostMapping(value = "/rtsp/push/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> status(@RequestParam long pid) {
        boolean alive = service.isAlive(pid);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("alive", String.valueOf(alive));
        body.add("pid", String.valueOf(pid));
        body.add("cmd", String.join(" ", service.getCommand(pid)));
        return ResponseEntity.ok(body);
    }
}

