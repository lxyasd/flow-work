package com.goat.rtsp;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class RtspPushService {
    private static final Map<Long, Process> PROCS = new ConcurrentHashMap<>();
    private static final Map<Long, List<String>> CMDS = new ConcurrentHashMap<>();
    private static final Map<String, Long> OUT_TO_PID = new ConcurrentHashMap<>();

    public static class Result {
        public boolean success;
        public String message;
        public long pid;
        public List<String> command;
    }

    public Result push(String ffmpeg, String input, String output,
                       boolean transcode, String vcodec, String preset, String acodec) {
        // If input is an image, use the specialized image push logic
        if (input != null && (input.endsWith(".jpg") || input.endsWith(".png") || input.endsWith(".jpeg"))) {
            return pushImage(ffmpeg, input, output);
        }

        List<String> cmd = buildPushCommand(ffmpeg, input, output, transcode, vcodec, preset, acodec);
        return executeCommand(cmd, output);
    }

    public List<String> buildPushCommand(String ffmpeg, String input, String output,
                                         boolean transcode, String vcodec, String preset, String acodec) {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpeg == null || ffmpeg.isBlank() ? "ffmpeg" : ffmpeg);
        cmd.add("-re");
        cmd.add("-stream_loop");
        cmd.add("-1");
        cmd.add("-i");
        cmd.add(input);
        if (transcode) {
            cmd.add("-c:v");
            cmd.add(vcodec == null || vcodec.isBlank() ? "libx264" : vcodec);
            cmd.add("-preset");
            cmd.add(preset == null || preset.isBlank() ? "veryfast" : preset);
            cmd.add("-c:a");
            cmd.add(acodec == null || acodec.isBlank() ? "aac" : acodec);
        } else {
            cmd.add("-c");
            cmd.add("copy");
        }
        String format = output != null && output.startsWith("rtmp") ? "flv" : "rtsp";
        cmd.add("-f");
        cmd.add(format);
        if ("rtsp".equals(format)) {
            cmd.add("-rtsp_transport");
            cmd.add("tcp");
        }
        cmd.add(output);
        return cmd;
    }

    public Result pushImage(String ffmpeg, String input, String output) {
        List<String> cmd = buildImagePushCommand(ffmpeg, input, output);
        return executeCommand(cmd, output);
    }

    public List<String> buildImagePushCommand(String ffmpeg, String input, String output) {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpeg == null || ffmpeg.isBlank() ? "ffmpeg" : ffmpeg);
        cmd.add("-re");
        cmd.add("-loop");
        cmd.add("1");
        cmd.add("-framerate");
        cmd.add("25");
        cmd.add("-i");
        cmd.add(input);
        cmd.add("-f");
        cmd.add("lavfi");
        cmd.add("-i");
        cmd.add("anullsrc=r=44100:cl=mono");
        cmd.add("-vf");
        cmd.add("scale=1280:720,format=yuv420p,drawbox=x=100:y=100:w=120:h=120:color=black@1.0:t=fill:enable='between(mod(t,5),0,1)'");
        cmd.add("-c:v");
        cmd.add("libx264");
        cmd.add("-preset");
        cmd.add("veryfast");
        cmd.add("-tune");
        cmd.add("stillimage");
        cmd.add("-pix_fmt");
        cmd.add("yuv420p");
        cmd.add("-c:a");
        cmd.add("aac");
        
        String format = output != null && output.startsWith("rtmp") ? "flv" : "rtsp";
        cmd.add("-f");
        cmd.add(format);
        if ("rtsp".equals(format)) {
            cmd.add("-rtsp_transport");
            cmd.add("tcp");
        }
        cmd.add(output);
        return cmd;
    }

    private Result executeCommand(List<String> cmd, String output) {
        Result r = new Result();
        r.command = cmd;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            r.pid = p.pid();
            PROCS.put(r.pid, p);
            CMDS.put(r.pid, cmd);
            OUT_TO_PID.put(output, r.pid);
            
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                long deadline = System.currentTimeMillis() + 5000;
                String line;
                boolean started = false;
                while (System.currentTimeMillis() < deadline && !started) {
                    if (br.ready()) {
                        line = br.readLine();
                        if (line == null) break;
                        if (line.contains("Output #0") || line.contains("Press [q] to stop")) {
                             started = true;
                             r.success = true;
                             r.message = "started";
                        }
                    } else {
                        Thread.sleep(100);
                    }
                }
                if (p.isAlive()) {
                    r.success = true;
                    r.message = "started";
                } else {
                    r.success = false;
                    r.message = "Process exited immediately";
                }
            }
        } catch (Exception e) {
            r.success = false;
            r.message = e.getMessage();
        }
        return r;
    }

    public boolean stop(long pid) {
        Process p = PROCS.remove(pid);
        CMDS.remove(pid);
        OUT_TO_PID.values().remove(pid);

        boolean ok = false;
        if (p != null) {
            p.destroy();
            ok = !p.isAlive();
            if (!ok) {
                p.destroyForcibly();
                ok = !p.isAlive();
            }
        } else {
            Optional<ProcessHandle> h = ProcessHandle.of(pid);
            if (h.isPresent()) {
                ok = h.get().destroy();
                if (h.get().isAlive()) {
                    ok = h.get().destroyForcibly();
                }
            }
        }
        return ok;
    }

    public boolean stopByOutput(String output) {
        Long pid = OUT_TO_PID.get(output);
        if (pid != null) {
            return stop(pid);
        }
        return false;
    }

    public boolean isAlive(long pid) {
        Optional<ProcessHandle> h = ProcessHandle.of(pid);
        return h.map(ProcessHandle::isAlive).orElse(false);
    }

    public List<String> getCommand(long pid) {
        return CMDS.getOrDefault(pid, List.of());
    }
}
