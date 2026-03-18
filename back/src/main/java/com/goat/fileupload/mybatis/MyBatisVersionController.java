package com.goat.fileupload.mybatis;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MyBatisVersionController {
    @GetMapping(value = "/mybatis/version", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MultiValueMap<String, String>> version(@RequestParam(defaultValue = "8.153.85.118") String host,
                                                                 @RequestParam(defaultValue = "3306") int port,
                                                                 @RequestParam(defaultValue = "mysql") String db,
                                                                 @RequestParam(defaultValue = "lxy") String user,
                                                                 @RequestParam(defaultValue = "lxylxy123") String password) {
        String url = String.format("jdbc:mysql://%s:%d/%s?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true", host, port, db);
        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", url, user, password);
        org.apache.ibatis.session.Configuration cfg = new org.apache.ibatis.session.Configuration();
        cfg.addMapper(VersionMapper.class);
        Environment env = new Environment("default", new JdbcTransactionFactory(), ds);
        cfg.setEnvironment(env);
        SqlSessionFactory factory = new SqlSessionFactoryBuilder().build(cfg);
        try (SqlSession session = factory.openSession()) {
            VersionMapper mapper = session.getMapper(VersionMapper.class);
            String v = mapper.version();
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("success", "true");
            body.add("version", v);
            body.add("url", url);
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("success", "false");
            body.add("error", e.getClass().getName());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
        }
    }
}
