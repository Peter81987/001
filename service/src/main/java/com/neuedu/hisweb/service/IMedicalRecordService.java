package com.neuedu.hisweb.service;

import com.neuedu.hisweb.entity.MedicalRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.neuedu.hisweb.entity.vo.MedicalRecordVo;

import java.io.Serializable;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author lynn
 * @since 2023-11-21
 */
public interface IMedicalRecordService extends IService<MedicalRecord> {
    MedicalRecord getByRid(Integer rid);
    boolean saveMedicalRecord(MedicalRecord medicalRecord);
    boolean completeVisit(Integer registID);
}
