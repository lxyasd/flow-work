package com.goat.rtsp;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HlsService {
    private final Map<Long, Process> procs = new HashMap<>();

    public static class Result {
        public boolean success;
        public String message;
        public long pid;
        public String key;
        public List<String> command;
        public String url;
    }

    public Result start(String ffmpeg, String input, String key, boolean transcode, String vcodec, String preset, String acodec) {
        File dir = new File("hls" + File.separator + key);
        dir.mkdirs();
        String m3u8 = new File(dir, "index.m3u8").getAbsolutePath();
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpeg == null || ffmpeg.isBlank() ? "ffmpeg" : ffmpeg);
        cmd.add("-re");
        if (input.startsWith("rtsp")) {
            cmd.add("-rtsp_transport");
            cmd.add("tcp");
        }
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
        cmd.add("-f");
        cmd.add("hls");
        cmd.add("-hls_time");
        cmd.add("2");
        cmd.add("-hls_list_size");
        cmd.add("6");
        cmd.add("-hls_flags");
        cmd.add("delete_segments+append_list");
        cmd.add(m3u8);
        Result r = new Result();
        r.command = cmd;
        r.key = key;
        r.url = "/hls/" + key + "/index.m3u8";
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            r.pid = p.pid();
            procs.put(r.pid, p);
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                long deadline = System.currentTimeMillis() + 3000;
                String line;
                while (System.currentTimeMillis() < deadline && (line = br.readLine()) != null) {
                    if (line.contains("hls") || line.contains("Opening '")) {
                        r.success = true;
                        r.message = "started";
                        break;
                    }
                    if (line.toLowerCase().contains("error") || line.contains("Could not")) {
                        r.success = false;
                        r.message = line;
                        break;
                    }
                }
            }
            if (!r.success) {
                r.success = true;
                r.message = r.message == null ? "started" : r.message;
            }
        } catch (Exception e) {
            r.success = false;
            r.message = e.getMessage();
        }
        return r;
    }

    public boolean stop(long pid) {
        Process p = procs.remove(pid);
        boolean ok = false;
        if (p != null) {
            p.destroy();
            ok = !p.isAlive();
            if (!ok) {
                p.destroyForcibly();
                ok = !p.isAlive();
            }
        }
        return ok;
    }
}

