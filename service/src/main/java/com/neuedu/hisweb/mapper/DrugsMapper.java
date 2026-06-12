package com.neuedu.hisweb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.hisweb.entity.Drugs;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DrugsMapper extends BaseMapper<Drugs> {

    /**
     * 查询常用药品（西药+中成药），取前20条
     * DrugsTypeID: 101=西药 102=中成药 103=中草药
     */
    @Select("""
        SELECT ID, DrugsCode, DrugsName, DrugsFormat, DrugsUnit, DrugsPrice, DrugsTypeID, MnemonicCode
        FROM drugs
        WHERE DelMark=1 AND DrugsTypeID IN (101, 102)
        ORDER BY ID
        LIMIT #{limit}
    """)
    List<Map<String, Object>> selectCommonDrugs(@Param("limit") int limit);

    /**
     * 搜索药品
     */
    @Select("""
        SELECT ID, DrugsCode, DrugsName, DrugsFormat, DrugsUnit, DrugsPrice, DrugsTypeID, MnemonicCode
        FROM drugs
        WHERE DelMark=1 AND DrugsTypeID IN (101, 102)
        AND (DrugsName LIKE CONCAT('%', #{keyword}, '%') OR MnemonicCode LIKE CONCAT('%', #{keyword}, '%') OR DrugsCode LIKE CONCAT('%', #{keyword}, '%'))
        ORDER BY ID
        LIMIT #{limit}
    """)
    List<Map<String, Object>> searchDrugs(@Param("keyword") String keyword, @Param("limit") int limit);

    /**
     * 查询常用草药（中草药），取前20条
     * DrugsTypeID: 103=中草药
     */
    @Select("""
        SELECT ID, DrugsCode, DrugsName, DrugsFormat, DrugsUnit, DrugsPrice, DrugsTypeID, MnemonicCode
        FROM drugs
        WHERE DelMark=1 AND DrugsTypeID = 103
        ORDER BY ID
        LIMIT #{limit}
    """)
    List<Map<String, Object>> selectCommonHerbal(@Param("limit") int limit);

    /**
     * 搜索草药（中草药）
     */
    @Select("""
        SELECT ID, DrugsCode, DrugsName, DrugsFormat, DrugsUnit, DrugsPrice, DrugsTypeID, MnemonicCode
        FROM drugs
        WHERE DelMark=1 AND DrugsTypeID = 103
        AND (DrugsName LIKE CONCAT('%', #{keyword}, '%') OR MnemonicCode LIKE CONCAT('%', #{keyword}, '%') OR DrugsCode LIKE CONCAT('%', #{keyword}, '%'))
        ORDER BY ID
        LIMIT #{limit}
    """)
    List<Map<String, Object>> searchHerbal(@Param("keyword") String keyword, @Param("limit") int limit);
}
