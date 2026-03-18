package com.goat.fileupload.modules.upload.controller;

import com.goat.fileupload.modules.upload.entity.UploadChunk;
import com.goat.fileupload.modules.upload.entity.UploadTask;
import com.goat.fileupload.modules.upload.mapper.UploadChunkMapper;
import com.goat.fileupload.modules.upload.mapper.UploadTaskMapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class UploadController {
    private SqlSessionFactory factory(String host, int port, String db, String user, String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", url, user, password);
        org.apache.ibatis.session.Configuration cfg = new org.apache.ibatis.session.Configuration();
        cfg.addMapper(UploadTaskMapper.class);
        cfg.addMapper(UploadChunkMapper.class);
        cfg.setMapUnderscoreToCamelCase(true);
        Environment env = new Environment("default", new JdbcTransactionFactory(), ds);
        cfg.setEnvironment(env);
        return new SqlSessionFactoryBuilder().build(cfg);
    }
    private Path tempRoot() {
        Path p = Paths.get(System.getProperty("user.dir"), "uploads", "temp").toAbsolutePath().normalize();
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    private Path mergedRoot() {
        Path p = Paths.get(System.getProperty("user.dir"), "uploads", "merged").toAbsolutePath().normalize();
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    public static class InitReq {
        public String fileHash;
        public String fileName;
        public Integer totalChunks;
    }

    public static class MergeReq {
        public String fileHash;
        public String fileName;
        public Integer totalChunks;
    }

    @PostMapping(value = "/api/upload/init", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> init(@RequestBody InitReq req,
                                                    @RequestParam(defaultValue = "8.153.85.118") String host,
                                                    @RequestParam(defaultValue = "3306") int port,
                                                    @RequestParam(defaultValue = "goat") String db,
                                                    @RequestParam(defaultValue = "lxy") String user,
                                                    @RequestParam(defaultValue = "lxylxy123") String password) {
        if (req == null || req.fileHash == null || req.fileHash.isBlank() || req.totalChunks == null || req.totalChunks <= 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "invalid request"));
        }
        Path dir = tempRoot().resolve(req.fileHash);
        List<Integer> uploaded = new ArrayList<>();
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            UploadTaskMapper tm = s.getMapper(UploadTaskMapper.class);
            UploadChunkMapper cm = s.getMapper(UploadChunkMapper.class);
            UploadTask t = tm.selectByHash(req.fileHash);
            if (t == null) {
                t = new UploadTask();
                t.setFileHash(req.fileHash);
                t.setFileName(req.fileName);
                t.setTotalChunks(req.totalChunks);
                t.setStatus(0);
                t.setStoragePath("");
                tm.insert(t);
            }
            uploaded = cm.selectUploadedIdx(req.fileHash);
            if (uploaded == null) uploaded = new ArrayList<>();
        } catch (Exception ignored) {}
        Map<String, Object> body = new HashMap<>();
        body.put("uploaded", uploaded);
        return ResponseEntity.ok(body);
    }

    @PostMapping(value = "/api/upload/chunk", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> uploadChunk(@RequestParam("file") MultipartFile file,
                                                                     @RequestParam("fileHash") String fileHash,
                                                                     @RequestParam("index") int index,
                                                                     @RequestParam("total") int total,
                                                                     @RequestParam("fileName") String fileName,
                                                                     @RequestParam(defaultValue = "8.153.85.118") String host,
                                                                     @RequestParam(defaultValue = "3306") int port,
                                                                     @RequestParam(defaultValue = "goat") String db,
                                                                     @RequestParam(defaultValue = "lxy") String user,
                                                                     @RequestParam(defaultValue = "lxylxy123") String password) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "file is empty"));
        }
        if (fileHash == null || fileHash.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "fileHash is empty"));
        }
        if (index < 0 || total <= 0 || index >= total) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", String.format("invalid index or total: index=%d, total=%d", index, total)));
        }
        Path dir = tempRoot().resolve(fileHash);
        Path target = dir.resolve("chunk-" + index);
        try {
            Files.createDirectories(dir);
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
                UploadTaskMapper tm = s.getMapper(UploadTaskMapper.class);
                UploadChunkMapper cm = s.getMapper(UploadChunkMapper.class);
                UploadTask t = tm.selectByHash(fileHash);
                if (t == null) {
                    t = new UploadTask();
                    t.setFileHash(fileHash);
                    t.setFileName(fileName);
                    t.setTotalChunks(total);
                    t.setStatus(0);
                    t.setStoragePath("");
                    tm.insert(t);
                }
                UploadChunk c = new UploadChunk();
                c.setFileHash(fileHash);
                c.setIdx(index);
                c.setSize(Files.size(target));
                c.setPath(target.toString());
                cm.upsert(c);
            } catch (Exception ignored) {}
            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("index", index);
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping(value = "/api/upload/merge", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> merge(@RequestBody MergeReq req,
                                                     @RequestParam(defaultValue = "8.153.85.118") String host,
                                                     @RequestParam(defaultValue = "3306") int port,
                                                     @RequestParam(defaultValue = "goat") String db,
                                                     @RequestParam(defaultValue = "lxy") String user,
                                                     @RequestParam(defaultValue = "lxylxy123") String password) {
        if (req == null || req.fileHash == null || req.fileHash.isBlank() || req.fileName == null || req.fileName.isBlank() || req.totalChunks == null || req.totalChunks <= 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "invalid request"));
        }
        Path dir = tempRoot().resolve(req.fileHash);
        try {
            if (!Files.exists(dir)) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("success", false, "error", "no chunks"));
            }
            for (int i = 0; i < req.totalChunks; i++) {
                Path c = dir.resolve("chunk-" + i);
                if (!Files.exists(c)) {
                    return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("success", false, "error", "missing chunk " + i));
                }
            }
            Path outDir = mergedRoot().resolve(req.fileHash);
            Files.createDirectories(outDir);
            String baseName = Paths.get(req.fileName).getFileName().toString();
            Path out = outDir.resolve(baseName).toAbsolutePath().normalize();
            try (java.io.OutputStream os = Files.newOutputStream(out)) {
                byte[] buf = new byte[1024 * 1024];
                for (int i = 0; i < req.totalChunks; i++) {
                    Path c = dir.resolve("chunk-" + i);
                    try (java.io.InputStream is = Files.newInputStream(c)) {
                        int n;
                        while ((n = is.read(buf)) > 0) {
                            os.write(buf, 0, n);
                        }
                    }
                }
            }
            try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
                UploadTaskMapper tm = s.getMapper(UploadTaskMapper.class);
                UploadTask t = tm.selectByHash(req.fileHash);
                if (t != null) {
                    t.setStatus(1);
                    t.setStoragePath(out.toString());
                    t.setCompletedAt(LocalDateTime.now());
                    tm.updateStatus(t);
                }
            } catch (Exception ignored) {}
            try {
                for (int i = 0; i < req.totalChunks; i++) {
                    Files.deleteIfExists(dir.resolve("chunk-" + i));
                }
                Files.deleteIfExists(dir);
            } catch (Exception ignored) {}
            String fileUrl = String.format("/video/file?path=%s", out.toString());
            Map<String, Object> body = new HashMap<>();
            body.put("success", true);
            body.put("fileUrl", fileUrl);
            body.put("storagePath", out.toString());
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("success", false, "error", e.getMessage()));
        }
    }
}

