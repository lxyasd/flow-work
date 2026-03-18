
CREATE TABLE IF NOT EXISTS `upload_tasks` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `file_hash` varchar(64) NOT NULL COMMENT '文件哈希',
  `file_name` varchar(256) DEFAULT NULL COMMENT '文件名',
  `total_chunks` int(11) DEFAULT '0' COMMENT '总分片数',
  `status` int(11) DEFAULT '0' COMMENT '状态:0-上传中,1-完成',
  `storage_path` varchar(1024) DEFAULT NULL COMMENT '存储路径',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `completed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_hash` (`file_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件上传任务表';

CREATE TABLE IF NOT EXISTS `upload_chunks` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `file_hash` varchar(64) NOT NULL COMMENT '文件哈希',
  `idx` int(11) NOT NULL COMMENT '分片索引',
  `size` bigint(20) DEFAULT '0' COMMENT '分片大小',
  `path` varchar(1024) DEFAULT NULL COMMENT '分片临时路径',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hash_idx` (`file_hash`,`idx`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件分片信息表';
