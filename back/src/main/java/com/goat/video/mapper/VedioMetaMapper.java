package com.goat.video.mapper;

import com.goat.video.entity.Vedio;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface VedioMetaMapper {
    @Insert("INSERT INTO goat.vedio_meta (`file_name`,`storage_path`,`extract_features_path`,`completed_at`,`file_type`) VALUES (#{fileName},#{storagePath},#{extractFeaturesPath},#{completedAt},#{fileType})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Vedio v);

    @Select("SELECT `id`,`file_name` AS fileName,`storage_path` AS storagePath,`extract_features_path` AS extractFeaturesPath,`completed_at` AS completedAt,`file_type` AS fileType FROM goat.vedio_meta WHERE `id`=#{id}")
    Vedio selectById(Long id);

    @Select("SELECT `id`,`file_name` AS fileName,`storage_path` AS storagePath,`extract_features_path` AS extractFeaturesPath,`completed_at` AS completedAt,`file_type` AS fileType FROM goat.vedio_meta WHERE `file_name`=#{name}")
    Vedio selectByName(String name);

    @Select("SELECT * FROM goat.vedio_meta")
    java.util.List<Vedio> selectAll();

    @Update("UPDATE goat.vedio_meta SET `storage_path`=#{storagePath},`extract_features_path`=#{extractFeaturesPath},`completed_at`=#{completedAt},`file_type`=#{fileType} WHERE `id`=#{id}")
    int update(Vedio v);

    @Delete("DELETE FROM goat.vedio_meta WHERE `id`=#{id}")
    int delete(Long id);
}

