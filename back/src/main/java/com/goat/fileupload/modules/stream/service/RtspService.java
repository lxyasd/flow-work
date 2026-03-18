package com.goat.fileupload.modules.stream.service;

import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;

public class RtspService {
    public byte[] snapshot(String url) throws IOException {
        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(url);
        if (url.startsWith("rtsp")) {
            grabber.setOption("rtsp_transport", "tcp");
            grabber.setOption("stimeout", "5000000");
        } else if (url.startsWith("rtmp")) {
            grabber.setOption("stimeout", "5000000");
        }
        try {
            grabber.start();
            Frame frame = grabber.grabImage();
            if (frame == null) {
                return new byte[0];
            }
            Java2DFrameConverter converter = new Java2DFrameConverter();
            BufferedImage image = converter.convert(frame);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", baos);
            return baos.toByteArray();
        } finally {
            try { grabber.stop(); } catch (Exception ignored) {}
            try { grabber.release(); } catch (Exception ignored) {}
        }
    }

    public Path saveSnapshot(String url, String target) throws IOException {
        byte[] data = snapshot(url);
        if (data.length == 0) {
            return null;
        }
        Path path;
        if (target == null || target.isBlank()) {
            Path dir = Paths.get(System.getProperty("user.dir"), "snapshots");
            Files.createDirectories(dir);
            String name = "snapshot_" + Instant.now().toEpochMilli() + ".jpg";
            path = dir.resolve(name);
        } else {
            Path t = Paths.get(target).normalize();
            if (target.endsWith(".jpg") || target.endsWith(".png")) {
                Path parent = t.getParent();
                if (parent != null) Files.createDirectories(parent);
                path = t;
            } else {
                Files.createDirectories(t);
                String name = "snapshot_" + Instant.now().toEpochMilli() + ".jpg";
                path = t.resolve(name);
            }
        }
        Files.write(path, data);
        return path.toAbsolutePath();
    }
}
