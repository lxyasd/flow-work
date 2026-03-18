package com.goat.fileupload.modules.stream.controller;

import com.goat.fileupload.modules.stream.service.RtspService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStream;
import java.nio.file.Path;

@RestController
public class RtspController {
    private final RtspService rtspService = new RtspService();

    @GetMapping(value = "/rtsp/snapshot", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> snapshot(@RequestParam String url) {
        try {
            byte[] data = rtspService.snapshot(url);
            if (data.length == 0) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new byte[0]);
            }
            return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(data);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new byte[0]);
        }
    }

    @PostMapping(value = "/rtsp/snapshot/save", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> save(@RequestParam String url,
                                                              @RequestParam(required = false) String path) {
        try {
            Path p = rtspService.saveSnapshot(url, path);
            if (p == null) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new LinkedMultiValueMap<>());
            }
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("path", p.toString());
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new LinkedMultiValueMap<>());
        }
    }

    @GetMapping(value = "/rtsp/mjpeg")
    public ResponseEntity<StreamingResponseBody> mjpeg(@RequestParam String url) {
        StreamingResponseBody body = outputStream -> {
            try {
                streamMjpeg(url, outputStream);
            } catch (Exception ignored) {}
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "multipart/x-mixed-replace;boundary=frame")
                .body(body);
    }

    private void streamMjpeg(String url, OutputStream os) {
        org.bytedeco.javacv.FFmpegFrameGrabber grabber = new org.bytedeco.javacv.FFmpegFrameGrabber(url);
        if (url.startsWith("rtsp")) {
            grabber.setOption("rtsp_transport", "tcp");
            grabber.setOption("stimeout", "5000000");
        } else if (url.startsWith("rtmp")) {
            grabber.setOption("stimeout", "5000000");
        }
        org.bytedeco.javacv.Java2DFrameConverter converter = new org.bytedeco.javacv.Java2DFrameConverter();
        try {
            grabber.start();
            while (true) {
                org.bytedeco.javacv.Frame frame;
                try {
                    frame = grabber.grabImage();
                } catch (org.bytedeco.javacv.FFmpegFrameGrabber.Exception e) {
                    break;
                }
                if (frame == null) {
                    break;
                }
                java.awt.image.BufferedImage image = converter.convert(frame);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                try {
                    javax.imageio.ImageIO.write(image, "jpg", baos);
                    byte[] jpg = baos.toByteArray();
                    os.write("--frame\r\n".getBytes());
                    os.write("Content-Type: image/jpeg\r\n".getBytes());
                    os.write(("Content-Length: " + jpg.length + "\r\n\r\n").getBytes());
                    os.write(jpg);
                    os.write("\r\n".getBytes());
                    os.flush();
                } catch (java.io.IOException e) {
                    break;
                }
            }
        } catch (org.bytedeco.javacv.FFmpegFrameGrabber.Exception e) {
        } finally {
            try { grabber.stop(); } catch (Exception ignored) {}
            try { grabber.release(); } catch (Exception ignored) {}
        }
    }
}
