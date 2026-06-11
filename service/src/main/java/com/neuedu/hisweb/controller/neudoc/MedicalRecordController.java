package com.neuedu.hisweb.controller.neudoc;


import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalRecord;
import com.neuedu.hisweb.service.IMedicalRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 *  前端控制器
 * </p>
 * 门诊医生-病历管理
 * @author lynn
 * @since 2023-11-21
 */
@RestController
@RequestMapping("/neudoc")
@CrossOrigin
public class MedicalRecordController {

    @Autowired
    private IMedicalRecordService iMedicalRecordService;

    /**
     * 根据挂号ID，获取患者的病历信息
     */
    @GetMapping("/getMedicalRecord")
    public JsonResult<MedicalRecord> getMedicalRecord(@RequestParam Integer rid) {
        MedicalRecord medicalRecord = iMedicalRecordService.getByRid(rid);
        return new JsonResult<MedicalRecord>(medicalRecord);
    }

    /**
     * 暂存病历（caseState=1）
     */
    @PostMapping("/saveTemp")
    public JsonResult<MedicalRecord> saveTemp(@RequestBody MedicalRecord medicalRecord) {
        medicalRecord.setCaseState(1);
        boolean rs = iMedicalRecordService.saveMedicalRecord(medicalRecord);
        if (rs) return new JsonResult<MedicalRecord>(medicalRecord);
        else return new JsonResult<>("暂存失败");
    }

    /**
     * 提交病历（caseState=2），同时更新挂号状态为已看诊
     */
    @PostMapping("/submit")
    public JsonResult<MedicalRecord> submit(@RequestBody MedicalRecord medicalRecord) {
        medicalRecord.setCaseState(2);
        boolean rs = iMedicalRecordService.saveMedicalRecord(medicalRecord);
        if (rs) return new JsonResult<MedicalRecord>(medicalRecord);
        else return new JsonResult<>("提交失败");
    }

    /**
     * 诊毕：更新挂号记录状态为已看诊(visitState=2)
     */
    @PostMapping("/complete/{registID}")
    public JsonResult<String> completeVisit(@PathVariable Integer registID) {
        boolean rs = iMedicalRecordService.completeVisit(registID);
        if (rs) {
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            return result;
        } else return new JsonResult<>("诊毕失败");
    }
}

