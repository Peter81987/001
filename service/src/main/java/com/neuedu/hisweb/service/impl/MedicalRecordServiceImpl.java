package com.neuedu.hisweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.neuedu.hisweb.entity.*;
import com.neuedu.hisweb.entity.vo.MedicalDiseaseVo;
import com.neuedu.hisweb.entity.vo.MedicalRecordVo;
import com.neuedu.hisweb.mapper.MedicalCardMapper;
import com.neuedu.hisweb.mapper.MedicalDiseaseMapper;
import com.neuedu.hisweb.mapper.MedicalRecordMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.service.IMedicalCardService;
import com.neuedu.hisweb.service.IMedicalRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author lynn
 * @since 2023-11-21
 */
@Service
public class MedicalRecordServiceImpl extends ServiceImpl<MedicalRecordMapper, MedicalRecord> implements IMedicalRecordService {

    @Autowired
    private MedicalDiseaseMapper medicalDiseaseMapper;
    @Autowired
    private RegisterMapper registerMapper;

    @Override
    public MedicalRecord getByRid(Integer rid) {
        return getBaseMapper().getOneByRid(rid);
    }

    @Override
    public boolean saveMedicalRecord(MedicalRecord medicalRecord) {
        // 根据registID查询是否已有病历
        LambdaQueryWrapper<MedicalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MedicalRecord::getRegistID, medicalRecord.getRegistID());
        MedicalRecord existing = getBaseMapper().selectOne(wrapper);

        int rs;
        if (existing != null) {
            medicalRecord.setId(existing.getId());
            rs = getBaseMapper().updateById(medicalRecord);
        } else {
            rs = getBaseMapper().insert(medicalRecord);
        }

        // 如果是"提交"(caseState=2)，改变患者状态为"已看诊"
        if (medicalRecord.getCaseState() != null && medicalRecord.getCaseState() == 2) {
            registerMapper.updateVisitState(medicalRecord.getRegistID(), 2);
        }

        return rs > 0;
    }

    @Override
    public boolean completeVisit(Integer registID) {
        // 诊毕：更新挂号记录状态为已看诊(2)
        int rs = registerMapper.updateVisitState(registID, 2);
        return rs > 0;
    }

}
