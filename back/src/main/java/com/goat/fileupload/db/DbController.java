package com.goat.fileupload.db;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

@RestController
public class DbController {
    @GetMapping(value = "/db/ping", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> ping(@RequestParam(defaultValue = "8.153.85.118") String host,
                                                              @RequestParam(defaultValue = "3306") int port,
                                                              @RequestParam(defaultValue = "mysql") String db,
                                                              @RequestParam(defaultValue = "root") String user,
                                                              @RequestParam(required = false) String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&autoReconnect=true&tcpKeepAlive=true", host, port, db);
        try (Connection conn = DriverManager.getConnection(url, user, password == null ? "" : password)) {
            try (Statement st = conn.createStatement()) {
                try (ResultSet rs = st.executeQuery("SELECT 1")) {
                    if (rs.next()) {
                        DatabaseMetaData md = conn.getMetaData();
                        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
                        body.add("success", "true");
                        body.add("url", url);
                        body.add("dbProductName", md.getDatabaseProductName());
                        body.add("dbProductVersion", md.getDatabaseProductVersion());
                        return ResponseEntity.ok(body);
                    }
                }
            }
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("success", "false");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
        } catch (Exception e) {
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("success", "false");
            body.add("error", e.getClass().getName());
            body.add("message", e.getMessage() == null ? "" : e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
        }
    }

    @PostMapping(value = "/db/exec", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> exec(@RequestParam String sql,
                                                              @RequestParam(defaultValue = "8.153.85.118") String host,
                                                              @RequestParam(defaultValue = "3306") int port,
                                                              @RequestParam(defaultValue = "mysql") String db,
                                                              @RequestParam(defaultValue = "lxy") String user,
                                                              @RequestParam(defaultValue = "lxylxy123") String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&autoReconnect=true&tcpKeepAlive=true", host, port, db);
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            try (Statement st = conn.createStatement()) {
                boolean r = st.execute(sql);
                MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
                body.add("success", "true");
                body.add("url", url);
                body.add("result", String.valueOf(r));
                return ResponseEntity.ok(body);
            }
        } catch (Exception e) {
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("success", "false");
            body.add("error", e.getClass().getName());
            body.add("message", e.getMessage() == null ? "" : e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
        }
    }
}
