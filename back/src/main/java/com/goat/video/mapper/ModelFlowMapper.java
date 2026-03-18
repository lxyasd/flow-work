package com.goat.video.mapper;

import com.goat.video.entity.ModelFlow;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ModelFlowMapper {
    @Insert("INSERT INTO goat.model_flow (`model_name`,`updated_at`,`modelloading`) VALUES (#{modelName},#{updatedAt},#{modelLoading})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ModelFlow m);

    @Select("SELECT `id`,`model_name` AS modelName,`updated_at` AS updatedAt,`modelloading` AS modelLoading FROM goat.model_flow WHERE `model_name`=#{name}")
    ModelFlow selectByName(String name);

    @Update("UPDATE goat.model_flow SET `updated_at`=#{updatedAt},`modelloading`=#{modelLoading} WHERE `id`=#{id}")
    int update(ModelFlow m);

    @Select("SELECT `id`,`model_name` AS modelName,`updated_at` AS updatedAt,`modelloading` AS modelLoading FROM goat.model_flow ORDER BY `updated_at` DESC")
    List<ModelFlow> selectAll();

    @Select("SELECT DISTINCT `model_name` FROM goat.model_flow ORDER BY `model_name`")
    List<String> selectAllNames();

    @Update("UPDATE goat.model_flow SET `modelloading`=#{status}")
    int updateAllLoading(@Param("status") int status);
}
