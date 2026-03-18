package com.goat.rtsp;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.nio.file.Files;

@RestController
public class HlsController {
    private final HlsService service = new HlsService();

    @PostMapping(value = "/rtsp/hls/start", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> start(@RequestParam String input,
                                                               @RequestParam String key,
                                                               @RequestParam(required = false) String ffmpeg,
                                                               @RequestParam(defaultValue = "true") boolean transcode,
                                                               @RequestParam(required = false, defaultValue = "libx264") String vcodec,
                                                               @RequestParam(required = false, defaultValue = "veryfast") String preset,
                                                               @RequestParam(required = false, defaultValue = "aac") String acodec) {
        HlsService.Result r = service.start(ffmpeg, input, key, transcode, vcodec, preset, acodec);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("success", String.valueOf(r.success));
        body.add("message", r.message == null ? "" : r.message);
        body.add("pid", String.valueOf(r.pid));
        body.add("url", r.url);
        body.add("cmd", String.join(" ", r.command));
        if (r.success) return ResponseEntity.ok(body);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @PostMapping(value = "/rtsp/hls/stop", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> stop(@RequestParam long pid) {
        boolean ok = service.stop(pid);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("success", String.valueOf(ok));
        body.add("pid", String.valueOf(pid));
        return ok ? ResponseEntity.ok(body) : ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @GetMapping(value = "/hls/{key}/{file}")
    public ResponseEntity<byte[]> hls(@PathVariable String key, @PathVariable String file) throws Exception {
        File f = new File("hls" + File.separator + key + File.separator + file);
        if (!f.exists()) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        byte[] b = Files.readAllBytes(f.toPath());
        HttpHeaders h = new HttpHeaders();
        if (file.endsWith(".m3u8")) h.setContentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"));
        else if (file.endsWith(".ts")) h.setContentType(MediaType.parseMediaType("video/MP2T"));
        else h.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().headers(h).body(b);
    }
}

