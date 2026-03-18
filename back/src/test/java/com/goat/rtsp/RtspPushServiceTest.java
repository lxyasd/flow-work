package com.goat.rtsp;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class RtspPushServiceTest {

    @Test
    public void testBuildImagePushCommand() {
        RtspPushService service = new RtspPushService();
        String ffmpeg = "ffmpeg";
        String input = "test.jpg";
        String output = "rtmp://127.0.0.1:1935/live/stream";
        
        List<String> cmd = service.buildImagePushCommand(ffmpeg, input, output);
        
        System.out.println("Generated Command: " + cmd);
        
        assertEquals("ffmpeg", cmd.get(0));
        assertTrue(cmd.contains("-loop"));
        assertTrue(cmd.contains("1"));
        assertTrue(cmd.contains("anullsrc=r=44100:cl=mono"));
        assertTrue(cmd.contains("stillimage"));
        assertEquals(output, cmd.get(cmd.size() - 1));
        
        // Verify specific complex filter
        boolean foundFilter = false;
        for (String arg : cmd) {
            if (arg.contains("drawbox=x=100")) {
                foundFilter = true;
                break;
            }
        }
        assertTrue(foundFilter, "Filter string not found");
    }

    @Test
    public void testBuildPushCommand() {
        RtspPushService service = new RtspPushService();
        String ffmpeg = "ffmpeg";
        String input = "test.mp4";
        String output = "rtsp://127.0.0.1:8554/live/stream";
        
        List<String> cmd = service.buildPushCommand(ffmpeg, input, output, true, "libx264", "veryfast", "aac");
        
        assertEquals("ffmpeg", cmd.get(0));
        assertTrue(cmd.contains("-re"));
        assertTrue(cmd.contains("-stream_loop"));
        assertTrue(cmd.contains("-1"));
        assertEquals(output, cmd.get(cmd.size() - 1));
    }
}
