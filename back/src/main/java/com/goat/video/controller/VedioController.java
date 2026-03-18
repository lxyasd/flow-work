package com.goat.video.controller;

import com.goat.video.entity.VideoUpload;
import com.goat.video.mapper.VedioMapper;
import com.goat.video.mapper.VedioMetaMapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class VedioController {
    private SqlSessionFactory factory(String host, int port, String db, String user, String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", url, user, password);
        org.apache.ibatis.session.Configuration cfg = new org.apache.ibatis.session.Configuration();
        cfg.addMapper(VedioMapper.class);
        cfg.addMapper(VedioMetaMapper.class);
        cfg.setMapUnderscoreToCamelCase(true);
        Environment env = new Environment("default", new JdbcTransactionFactory(), ds);
        cfg.setEnvironment(env);
        return new SqlSessionFactoryBuilder().build(cfg);
    }

    @GetMapping(value = "/vedio/get", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> get(@RequestParam Long id,
                                 @RequestParam(defaultValue = "8.153.85.118") String host,
                                 @RequestParam(defaultValue = "3306") int port,
                                 @RequestParam(defaultValue = "goat") String db,
                                 @RequestParam(defaultValue = "lxy") String user,
                                 @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            VedioMapper m = s.getMapper(VedioMapper.class);
            VideoUpload v = m.selectById(id);
            if (v == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            return ResponseEntity.ok(v);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @PostMapping(value = "/vedio/create", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> create(@RequestParam String fileMd5,
                                    @RequestParam String fileName,
                                    @RequestParam Long fileSize,
                                    @RequestParam Integer chunkSize,
                                    @RequestParam Integer totalChunks,
                                    @RequestParam(defaultValue = "0") Integer status,
                                    @RequestParam(required = false, defaultValue = "") String storagePath,
                                    @RequestParam(defaultValue = "8.153.85.118") String host,
                                    @RequestParam(defaultValue = "3306") int port,
                                    @RequestParam(defaultValue = "goat") String db,
                                    @RequestParam(defaultValue = "lxy") String user,
                                    @RequestParam(defaultValue = "lxylxy123") String password) {
        VideoUpload v = new VideoUpload();
        v.setFileMd5(fileMd5);
        v.setFileName(fileName);
        v.setFileSize(fileSize);
        v.setChunkSize(chunkSize);
        v.setTotalChunks(totalChunks);
        v.setStatus(status);
        v.setStoragePath(storagePath);
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            VedioMapper m = s.getMapper(VedioMapper.class);
            int i = m.insert(v);
            if (i > 0) return ResponseEntity.ok(v);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(0);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @PutMapping(value = "/vedio/update", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> update(@RequestParam Long id,
                                    @RequestParam Integer status,
                                    @RequestParam(required = false, defaultValue = "") String storagePath,
                                    @RequestParam(required = false) String completedAt,
                                    @RequestParam(defaultValue = "8.153.85.118") String host,
                                    @RequestParam(defaultValue = "3306") int port,
                                    @RequestParam(defaultValue = "goat") String db,
                                    @RequestParam(defaultValue = "lxy") String user,
                                    @RequestParam(defaultValue = "lxylxy123") String password) {
        VideoUpload v = new VideoUpload();
        v.setId(id);
        v.setStatus(status);
        v.setStoragePath(storagePath);
        if (completedAt != null && !completedAt.isBlank()) {
            v.setCompletedAt(java.time.LocalDateTime.parse(completedAt));
        }
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            VedioMapper m = s.getMapper(VedioMapper.class);
            int i = m.updateStatus(v);
            return ResponseEntity.ok(i);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @DeleteMapping(value = "/vedio/delete", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> delete(@RequestParam Long id,
                                    @RequestParam(defaultValue = "8.153.85.118") String host,
                                    @RequestParam(defaultValue = "3306") int port,
                                    @RequestParam(defaultValue = "goat") String db,
                                    @RequestParam(defaultValue = "lxy") String user,
                                    @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            VedioMapper m = s.getMapper(VedioMapper.class);
            int i = m.delete(id);
            return ResponseEntity.ok(i);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @GetMapping(value = "/vedio/getByMd5", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> getByMd5(@RequestParam String md5,
                                      @RequestParam(defaultValue = "8.153.85.118") String host,
                                      @RequestParam(defaultValue = "3306") int port,
                                      @RequestParam(defaultValue = "goat") String db,
                                      @RequestParam(defaultValue = "lxy") String user,
                                      @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            VedioMapper m = s.getMapper(VedioMapper.class);
            VideoUpload v = m.selectByMd5(md5);
            if (v == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            return ResponseEntity.ok(v);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getClass().getName());
        }
    }

    @GetMapping(value = "/vedio/meta/info", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> metaInfo(@RequestParam String name,
                                      @RequestParam(defaultValue = "8.153.85.118") String host,
                                      @RequestParam(defaultValue = "3306") int port,
                                      @RequestParam(defaultValue = "goat") String db,
                                      @RequestParam(defaultValue = "lxy") String user,
                                      @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            VedioMetaMapper m = s.getMapper(VedioMetaMapper.class);
            com.goat.video.entity.Vedio v = m.selectByName(name);
            if (v == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            java.util.Map<String, Object> body = new java.util.HashMap<>();
            body.put("fileName", v.getFileName());
            body.put("completedAt", v.getCompletedAt());
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @GetMapping(value = "/vedio/meta/list", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> metaList(@RequestParam(defaultValue = "8.153.85.118") String host,
                                      @RequestParam(defaultValue = "3306") int port,
                                      @RequestParam(defaultValue = "goat") String db,
                                      @RequestParam(defaultValue = "lxy") String user,
                                      @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            VedioMetaMapper m = s.getMapper(VedioMetaMapper.class);
            java.util.List<com.goat.video.entity.Vedio> list = m.selectAll();
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @PostMapping(value = "/vedio/meta/migrate/fileType", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> migrateFileType(@RequestParam(defaultValue = "8.153.85.118") String host,
                                             @RequestParam(defaultValue = "3306") int port,
                                             @RequestParam(defaultValue = "goat") String db,
                                             @RequestParam(defaultValue = "lxy") String user,
                                             @RequestParam(defaultValue = "lxylxy123") String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        try (java.sql.Connection conn = java.sql.DriverManager.getConnection(url, user, password)) {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=? AND table_name='vedio_meta' AND column_name='file_type'")) {
                ps.setString(1, db);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    boolean exists = false;
                    if (rs.next()) exists = rs.getInt(1) > 0;
                    if (!exists) {
                        try (java.sql.Statement st = conn.createStatement()) {
                            st.executeUpdate("ALTER TABLE vedio_meta ADD COLUMN file_type INT NOT NULL DEFAULT 0");
                        }
                    }
                }
            }
            return ResponseEntity.ok(java.util.Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(java.util.Map.of("success", false, "error", e.getMessage()));
        }
    }

    @PostMapping(value = "/vedio/meta/create", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> createMeta(@RequestParam String fileName,
                                        @RequestParam String storagePath,
                                        @RequestParam(defaultValue = "") String extractFeaturesPath,
                                        @RequestParam(required = false) String completedAt,
                                        @RequestParam Integer fileType,
                                        @RequestParam(defaultValue = "8.153.85.118") String host,
                                        @RequestParam(defaultValue = "3306") int port,
                                        @RequestParam(defaultValue = "goat") String db,
                                        @RequestParam(defaultValue = "lxy") String user,
                                        @RequestParam(defaultValue = "lxylxy123") String password) {
        com.goat.video.entity.Vedio v = new com.goat.video.entity.Vedio();
        v.setFileName(fileName);
        v.setStoragePath(storagePath);
        v.setExtractFeaturesPath(extractFeaturesPath);
        if (completedAt != null && !completedAt.isBlank()) {
            v.setCompletedAt(java.time.LocalDateTime.parse(completedAt));
        } else {
            v.setCompletedAt(java.time.LocalDateTime.now());
        }
        v.setFileType(fileType);
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            VedioMetaMapper m = s.getMapper(VedioMetaMapper.class);
            int i = m.insert(v);
            if (i > 0) return ResponseEntity.ok(v);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(0);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }
}
