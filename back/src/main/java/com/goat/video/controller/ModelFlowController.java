package com.goat.video.controller;

import com.goat.video.entity.ModelFlow;
import com.goat.video.mapper.ModelFlowMapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestController
public class ModelFlowController {
    private SqlSessionFactory factory(String host, int port, String db, String user, String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", url, user, password);
        org.apache.ibatis.session.Configuration cfg = new org.apache.ibatis.session.Configuration();
        cfg.addMapper(ModelFlowMapper.class);
        cfg.setMapUnderscoreToCamelCase(true);
        Environment env = new Environment("default", new JdbcTransactionFactory(), ds);
        cfg.setEnvironment(env);
        return new SqlSessionFactoryBuilder().build(cfg);
    }

    @GetMapping(value = "/model/flow/extract", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> extract(@RequestParam String dir) {
        try {
            Path p = Paths.get(dir).toAbsolutePath().normalize();
            if (!Files.exists(p) || !Files.isDirectory(p)) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ArrayList<>());
            List<String> names = new ArrayList<>();
            try (var stream = Files.list(p)) {
                stream.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().toLowerCase().endsWith(".pth"))
                        .map(f -> f.getFileName().toString())
                        .map(s -> s.contains(".") ? s.substring(0, s.lastIndexOf('.')) : s)
                        .distinct()
                        .sorted()
                        .forEach(names::add);
            }
            return ResponseEntity.ok(names);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ArrayList<>());
        }
    }

    @PostMapping(value = "/model/flow/import", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ModelFlow>> importModels(@RequestParam String dir,
                                                        @RequestParam(defaultValue = "1") Integer loading,
                                                        @RequestParam(defaultValue = "8.153.85.118") String host,
                                                        @RequestParam(defaultValue = "3306") int port,
                                                        @RequestParam(defaultValue = "goat") String db,
                                                        @RequestParam(defaultValue = "lxy") String user,
                                                        @RequestParam(defaultValue = "lxylxy123") String password) {
        List<ModelFlow> result = new ArrayList<>();
        try {
            Path p = Paths.get(dir).toAbsolutePath().normalize();
            if (!Files.exists(p) || !Files.isDirectory(p)) return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
            List<Path> files = new ArrayList<>();
            try (var stream = Files.list(p)) {
                stream.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().toLowerCase().endsWith(".pth"))
                        .sorted(Comparator.comparing(Path::getFileName))
                        .forEach(files::add);
            }
            try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
                ModelFlowMapper m = s.getMapper(ModelFlowMapper.class);
                for (Path f : files) {
                    String base = f.getFileName().toString();
                    String name = base.contains(".") ? base.substring(0, base.lastIndexOf('.')) : base;
                    ModelFlow exist = m.selectByName(name);
                    LocalDateTime updated = LocalDateTime.ofInstant(Instant.ofEpochMilli(Files.getLastModifiedTime(f).toMillis()), ZoneId.systemDefault());
                    if (exist == null) {
                        ModelFlow item = new ModelFlow();
                        item.setModelName(name);
                        item.setUpdatedAt(updated);
                        item.setModelLoading(loading);
                        m.insert(item);
                        result.add(item);
                    } else {
                        exist.setUpdatedAt(updated);
                        exist.setModelLoading(loading);
                        m.update(exist);
                        result.add(exist);
                    }
                }
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ArrayList<>());
        }
    }

    @GetMapping(value = "/model/flow/list", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ModelFlow>> list(@RequestParam(defaultValue = "8.153.85.118") String host,
                                                @RequestParam(defaultValue = "3306") int port,
                                                @RequestParam(defaultValue = "goat") String db,
                                                @RequestParam(defaultValue = "lxy") String user,
                                                @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            ModelFlowMapper m = s.getMapper(ModelFlowMapper.class);
            List<ModelFlow> list = m.selectAll();
            return ResponseEntity.ok(list);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ArrayList<>());
        }
    }

    @PostMapping(value = "/model/flow/add", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> add(@RequestParam String name,
                                 @RequestParam(defaultValue = "1") Integer loading,
                                 @RequestParam(defaultValue = "8.153.85.118") String host,
                                 @RequestParam(defaultValue = "3306") int port,
                                 @RequestParam(defaultValue = "goat") String db,
                                 @RequestParam(defaultValue = "lxy") String user,
                                 @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            ModelFlowMapper m = s.getMapper(ModelFlowMapper.class);
            ModelFlow exist = m.selectByName(name);
            if (exist == null) {
                ModelFlow item = new ModelFlow();
                item.setModelName(name);
                item.setUpdatedAt(LocalDateTime.now());
                item.setModelLoading(loading);
                m.insert(item);
                return ResponseEntity.ok(item);
            } else {
                exist.setUpdatedAt(LocalDateTime.now());
                exist.setModelLoading(loading);
                m.update(exist);
                return ResponseEntity.ok(exist);
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ArrayList<>());
        }
    }

    @GetMapping(value = "/model/flow/names", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> names(@RequestParam(defaultValue = "8.153.85.118") String host,
                                              @RequestParam(defaultValue = "3306") int port,
                                              @RequestParam(defaultValue = "goat") String db,
                                              @RequestParam(defaultValue = "lxy") String user,
                                              @RequestParam(defaultValue = "lxylxy123") String password) {
        try (SqlSession s = factory(host, port, db, user, password).openSession()) {
            ModelFlowMapper m = s.getMapper(ModelFlowMapper.class);
            List<String> names = m.selectAllNames();
            return ResponseEntity.ok(names);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ArrayList<>());
        }
    }

    @PostMapping(value = "/model/flow/migrate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> migrate(@RequestParam(defaultValue = "8.153.85.118") String host,
                                     @RequestParam(defaultValue = "3306") int port,
                                     @RequestParam(defaultValue = "goat") String db,
                                     @RequestParam(defaultValue = "lxy") String user,
                                     @RequestParam(defaultValue = "lxylxy123") String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        try (java.sql.Connection conn = java.sql.DriverManager.getConnection(url, user, password)) {
            boolean hasLoading = false, hasEffect = false;
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT COLUMN_NAME FROM information_schema.columns WHERE table_schema=? AND table_name='model_flow'")) {
                ps.setString(1, db);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String c = rs.getString(1);
                        if ("modelloading".equalsIgnoreCase(c)) hasLoading = true;
                        if ("model_effect".equalsIgnoreCase(c)) hasEffect = true;
                    }
                }
            }
            try (java.sql.Statement st = conn.createStatement()) {
                if (!hasLoading && hasEffect) {
                    st.executeUpdate("ALTER TABLE model_flow CHANGE COLUMN model_effect modelloading INT NOT NULL DEFAULT 1");
                } else if (!hasLoading) {
                    st.executeUpdate("ALTER TABLE model_flow ADD COLUMN modelloading INT NOT NULL DEFAULT 1");
                } else {
                    st.executeUpdate("ALTER TABLE model_flow MODIFY COLUMN modelloading INT NOT NULL DEFAULT 1");
                }
            }
            return ResponseEntity.ok(java.util.Map.of("success", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(java.util.Map.of("success", false, "error", e.getMessage()));
        }
    }

    @PostMapping(value = "/model/flow/load", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> load(@RequestParam String name,
                                  @RequestParam(defaultValue = "8.153.85.118") String host,
                                  @RequestParam(defaultValue = "3306") int port,
                                  @RequestParam(defaultValue = "goat") String db,
                                  @RequestParam(defaultValue = "lxy") String user,
                                  @RequestParam(defaultValue = "lxylxy123") String password) {
        Path cfg = Paths.get("D:\\graduate\\back-python\\exft\\config.ini").toAbsolutePath().normalize();
        String pth = name.toLowerCase().endsWith(".pth") ? name : (name + ".pth");
        try (SqlSession s = factory(host, port, db, user, password).openSession(true)) {
            try {
                String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
                try (java.sql.Connection conn = java.sql.DriverManager.getConnection(url, user, password)) {
                    try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=? AND table_name='model_flow' AND column_name='modelloading'")) {
                        ps.setString(1, db);
                        try (java.sql.ResultSet rs = ps.executeQuery()) {
                            boolean exists = false;
                            if (rs.next()) exists = rs.getInt(1) > 0;
                            if (!exists) {
                                try (java.sql.Statement st = conn.createStatement()) {
                                    st.executeUpdate("ALTER TABLE model_flow ADD COLUMN modelloading INT NOT NULL DEFAULT 1");
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
            try {
                ModelFlowMapper m = s.getMapper(ModelFlowMapper.class);
                m.updateAllLoading(1);
                ModelFlow item = m.selectByName(name);
                if (item == null) {
                    item = new ModelFlow();
                    item.setModelName(name);
                    item.setUpdatedAt(LocalDateTime.now());
                    item.setModelLoading(0);
                    m.insert(item);
                } else {
                    item.setUpdatedAt(LocalDateTime.now());
                    item.setModelLoading(0);
                    m.update(item);
                }
            } catch (Exception ignored) {}
            List<String> lines = new ArrayList<>();
            if (Files.exists(cfg)) {
                List<String> src = Files.readAllLines(cfg);
                boolean inModel = false;
                boolean wrote = false;
                for (String line : src) {
                    String t = line.trim();
                    if (t.startsWith("[") && t.endsWith("]")) {
                        inModel = "[model]".equalsIgnoreCase(t);
                        lines.add(line);
                        continue;
                    }
                    if (inModel && t.toLowerCase().startsWith("pth")) {
                        lines.add("pth = " + pth);
                        wrote = true;
                    } else {
                        lines.add(line);
                    }
                }
                if (!wrote) {
                    // ensure [model] section exists
                    lines.add("[model]");
                    lines.add("pth = " + pth);
                }
            } else {
                Files.createDirectories(cfg.getParent());
                lines.add("[model]");
                lines.add("pth = " + pth);
            }
            Files.write(cfg, lines);
            return ResponseEntity.ok(java.util.Map.of("success", true, "model", name, "config", cfg.toString()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(java.util.Map.of("success", false, "error", e.getMessage()));
        }
    }
}
