package com.goat.video.mapper;

import com.goat.video.entity.VideoUpload;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface VedioMapper {
    @Insert("INSERT INTO goat.vedio (`file_md5`,`file_name`,`file_size`,`chunk_size`,`total_chunks`,`status`,`storage_path`) VALUES (#{fileMd5},#{fileName},#{fileSize},#{chunkSize},#{totalChunks},#{status},#{storagePath})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(VideoUpload v);

    @Select("SELECT `id`,`file_md5` AS fileMd5,`file_name` AS fileName,`file_size` AS fileSize,`chunk_size` AS chunkSize,`total_chunks` AS totalChunks,`status`,`storage_path` AS storagePath,`created_at` AS createdAt,`updated_at` AS updatedAt,`completed_at` AS completedAt FROM goat.vedio WHERE `id`=#{id}")
    VideoUpload selectById(Long id);

    @Select("SELECT `id`,`file_md5` AS fileMd5,`file_name` AS fileName,`file_size` AS fileSize,`chunk_size` AS chunkSize,`total_chunks` AS totalChunks,`status`,`storage_path` AS storagePath,`created_at` AS createdAt,`updated_at` AS updatedAt,`completed_at` AS completedAt FROM goat.vedio WHERE `file_md5`=#{md5}")
    VideoUpload selectByMd5(String md5);

    @Update("UPDATE goat.vedio SET `status`=#{status},`storage_path`=#{storagePath},`completed_at`=#{completedAt} WHERE `id`=#{id}")
    int updateStatus(VideoUpload v);

    @Delete("DELETE FROM goat.vedio WHERE `id`=#{id}")
    int delete(Long id);
}
