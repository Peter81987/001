package com.neuedu.hisweb.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.hisweb.entity.MedicalDisease;
import com.neuedu.hisweb.entity.vo.MedicalDiseaseVo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author lynn
 * @since 2023-11-21
 */
@Mapper
public interface MedicalDiseaseMapper extends BaseMapper<MedicalDisease> {

    @Select("""
        select m.id,m.MedicalId,m.RegistId,m.DiseaseId,d.DiseaseCode,d.DiseaseICD,
                d.DiseaseName,m.DiagnoseType,m.GetSiskDate,m.DiagnoseCate
        from MedicalDisease m
        left join Disease d on m.DiseaseId=d.id
        where m.RegistId=#{rid} and m.DiagnoseType=#{type}
    """)
    public List<MedicalDiseaseVo> getListByRid(@Param("rid") Integer rid, @Param("type") Integer type);

    @Insert("""
        INSERT INTO MedicalDisease(MedicalId, RegistId, DiseaseId, DiagnoseType, GetSiskDate, DiagnoseCate)
        VALUES(#{medicalID}, #{registID}, #{diseaseID}, #{diagnoseType}, #{getSiskDate}, #{diagnoseCate})
    """)
    int insertDisease(@Param("medicalID") Integer medicalID,
                      @Param("registID") Integer registID,
                      @Param("diseaseID") Integer diseaseID,
                      @Param("diagnoseType") Integer diagnoseType,
                      @Param("getSiskDate") java.time.LocalDateTime getSiskDate,
                      @Param("diagnoseCate") Integer diagnoseCate);

    @Delete("DELETE FROM MedicalDisease WHERE ID=#{id}")
    int deleteDisease(@Param("id") Integer id);

    /**
     * 根据挂号ID查询MedicalDisease记录，用于获取MedicalId
     */
    @Select("SELECT MedicalId FROM MedicalDisease WHERE RegistId=#{registID} LIMIT 1")
    Integer getMedicalIdByRegistId(@Param("registID") Integer registID);
}
