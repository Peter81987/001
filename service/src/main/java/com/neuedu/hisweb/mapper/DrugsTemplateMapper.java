package com.neuedu.hisweb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.hisweb.entity.DrugsTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DrugsTemplateMapper extends BaseMapper<DrugsTemplate> {

    @Select("""
        SELECT t.ID, t.Name, t.UserID, t.Scope,
        CASE t.Scope WHEN '1' THEN '全院' WHEN '2' THEN '科室' WHEN '3' THEN '个人' ELSE '' END as ScopeName
        FROM drugstemplate t
        WHERE t.DelMark=1
        ORDER BY t.ID
    """)
    List<Map<String, Object>> selectTemplateList();
}
