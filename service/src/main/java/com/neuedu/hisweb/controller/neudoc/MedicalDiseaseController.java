package com.neuedu.hisweb.controller.neudoc;


import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalDisease;
import com.neuedu.hisweb.entity.vo.MedicalDiseaseVo;
import com.neuedu.hisweb.mapper.MedicalDiseaseMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 * 门诊医生-诊断管理
 */
@RestController
@RequestMapping("/neudoc/disease")
@CrossOrigin
public class MedicalDiseaseController {

    @Autowired
    private MedicalDiseaseMapper medicalDiseaseMapper;

    /**
     * 根据挂号ID和诊断类型获取诊断列表
     * type=1 西医诊断  type=2 中医诊断
     */
    @GetMapping("/list")
    public JsonResult<List<MedicalDiseaseVo>> getList(@RequestParam Integer registID,
                                                       @RequestParam(defaultValue = "1") Integer type) {
        List<MedicalDiseaseVo> list = medicalDiseaseMapper.getListByRid(registID, type);
        JsonResult<List<MedicalDiseaseVo>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 新增诊断
     */
    @PostMapping("/add")
    public JsonResult<String> addDisease(@RequestBody MedicalDisease medicalDisease) {
        try {
            Integer medicalID = medicalDisease.getMedicalID();
            // 如果medicalID为空，尝试从已有诊断记录获取
            if (medicalID == null) {
                Integer existMedicalId = medicalDiseaseMapper.getMedicalIdByRegistId(medicalDisease.getRegistID());
                medicalID = existMedicalId;
            }
            // 使用手写SQL插入，避免MyBatis-Plus字段映射问题
            int rs = medicalDiseaseMapper.insertDisease(
                    medicalID,
                    medicalDisease.getRegistID(),
                    medicalDisease.getDiseaseID(),
                    medicalDisease.getDiagnoseType(),
                    java.time.LocalDateTime.now(),
                    medicalDisease.getDiagnoseCate()
            );
            if (rs > 0) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(true);
                return result;
            }
            else return new JsonResult<>("添加诊断失败");
        } catch (Exception e) {
            e.printStackTrace();
            return new JsonResult<>("添加诊断异常：" + e.getMessage());
        }
    }

    /**
     * 删除诊断
     */
    @PostMapping("/del")
    public JsonResult<String> delDisease(@RequestParam Integer id) {
        int rs = medicalDiseaseMapper.deleteDisease(id);
        if (rs > 0) {
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            return result;
        } else return new JsonResult<>("删除诊断失败");
    }
}
