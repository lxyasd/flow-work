package com.goat.fileupload.modules.upload.mapper;

import com.goat.fileupload.modules.upload.entity.UploadTask;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface UploadTaskMapper {
    @Insert("INSERT INTO goat.upload_tasks (`file_hash`,`file_name`,`total_chunks`,`status`,`storage_path`) VALUES (#{fileHash},#{fileName},#{totalChunks},#{status},#{storagePath})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UploadTask t);

    @Select("SELECT `id`,`file_hash` AS fileHash,`file_name` AS fileName,`total_chunks` AS totalChunks,`status`,`storage_path` AS storagePath,`created_at` AS createdAt,`updated_at` AS updatedAt,`completed_at` AS completedAt FROM goat.upload_tasks WHERE `file_hash`=#{hash}")
    UploadTask selectByHash(String hash);

    @Update("UPDATE goat.upload_tasks SET `status`=#{status},`storage_path`=#{storagePath},`completed_at`=#{completedAt} WHERE `id`=#{id}")
    int updateStatus(UploadTask t);
}

