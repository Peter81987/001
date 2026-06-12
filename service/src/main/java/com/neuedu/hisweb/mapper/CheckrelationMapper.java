package com.neuedu.hisweb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.hisweb.entity.Checkrelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CheckrelationMapper extends BaseMapper<Checkrelation> {

    @Select("SELECT cr.ID as id, cr.CheckProjID as itemID, cr.Position as checkPart, " +
            "f.ItemCode as itemCode, f.ItemName as itemName, f.Format as format, f.Price as price " +
            "FROM checkrelation cr " +
            "INNER JOIN fmeditem f ON cr.CheckProjID = f.ID " +
            "WHERE cr.CheckTempID = #{templateID}")
    List<Map<String, Object>> selectDetailsByTemplateId(Integer templateID);
}
