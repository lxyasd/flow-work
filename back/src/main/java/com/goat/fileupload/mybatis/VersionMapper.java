package com.goat.fileupload.mybatis;

import org.apache.ibatis.annotations.Select;

public interface VersionMapper {
    @Select("SELECT VERSION()")
    String version();
}
