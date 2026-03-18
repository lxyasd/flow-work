package com.goat.fileupload.modules.upload.mapper;

import com.goat.fileupload.modules.upload.entity.UploadChunk;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface UploadChunkMapper {
    @Insert("INSERT INTO goat.upload_chunks (`file_hash`,`idx`,`size`,`path`) VALUES (#{fileHash},#{idx},#{size},#{path}) ON DUPLICATE KEY UPDATE `size`=VALUES(`size`),`path`=VALUES(`path`)")
    int upsert(UploadChunk c);

    @Select("SELECT `idx` FROM goat.upload_chunks WHERE `file_hash`=#{hash} ORDER BY `idx`")
    List<Integer> selectUploadedIdx(String hash);

    @Select("SELECT COUNT(1) FROM goat.upload_chunks WHERE `file_hash`=#{hash}")
    int countByHash(String hash);
}

