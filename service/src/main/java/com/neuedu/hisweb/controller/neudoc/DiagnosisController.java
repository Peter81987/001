package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalRecord;
import com.neuedu.hisweb.mapper.MedicalRecordMapper;
import com.neuedu.hisweb.service.IMedicalRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 门诊医生-门诊确诊管理
 */
@RestController
@RequestMapping("/neudoc/diagnosis")
@CrossOrigin
public class DiagnosisController {

    @Autowired
    private IMedicalRecordService iMedicalRecordService;

    @Autowired
    private MedicalRecordMapper medicalRecordMapper;

    /**
     * 获取确诊信息
     */
    @GetMapping("/get")
    public JsonResult<Map<String, Object>> getDiagnosis(@RequestParam Integer registID) {
        try {
            MedicalRecord record = iMedicalRecordService.getByRid(registID);
            if (record != null) {
                java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
                map.put("finalDiagnosis", record.getDiagnosis());
                map.put("diagnosisBasis", record.getCheckResult());
                map.put("handling", record.getHandling());
                JsonResult<Map<String, Object>> result = new JsonResult<>();
                result.setResult(true);
                result.setData(map);
                return result;
            }
            return new JsonResult<>("暂无确诊记录");
        } catch (Exception e) {
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }

    /**
     * 保存确诊信息
     */
    @PostMapping("/save")
    public JsonResult<String> saveDiagnosis(@RequestBody Map<String, Object> params) {
        try {
            Integer registID = (Integer) params.get("registID");
            if (registID == null) {
                return new JsonResult<>("挂号ID不能为空");
            }
            MedicalRecord record = iMedicalRecordService.getByRid(registID);
            if (record == null) {
                record = new MedicalRecord();
                record.setRegistID(registID);
                record.setCaseState(2);
            }
            if (params.get("finalDiagnosis") != null) {
                record.setDiagnosis(params.get("finalDiagnosis").toString());
            }
            if (params.get("diagnosisBasis") != null) {
                record.setCheckResult(params.get("diagnosisBasis").toString());
            }
            if (params.get("handling") != null) {
                record.setHandling(params.get("handling").toString());
            }
            boolean rs = iMedicalRecordService.saveMedicalRecord(record);
            if (rs) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(true);
                result.setData("确诊保存成功");
                return result;
            } else {
                return new JsonResult<>("保存失败");
            }
        } catch (Exception e) {
            return new JsonResult<>("保存异常：" + e.getMessage());
        }
    }
}
