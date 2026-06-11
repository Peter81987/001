package com.neuedu.hisweb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.hisweb.entity.DrugsDetailed;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DrugsDetailedMapper extends BaseMapper<DrugsDetailed> {

    @Select("""
        SELECT d.ID, d.DrugsTempID, d.DrugsID, d.DrugsUsage, d.Dosage, d.Frequency,
               dr.DrugsName, dr.DrugsFormat, dr.DrugsUnit, dr.DrugsPrice
        FROM drugsdetailed d
        LEFT JOIN drugs dr ON d.DrugsID=dr.ID
        WHERE d.DrugsTempID=#{templateID}
    """)
    List<Map<String, Object>> selectTemplateDetails(@Param("templateID") Integer templateID);
}
