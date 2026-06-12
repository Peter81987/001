package com.neuedu.hisweb.controller.neudoc;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalRecord;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.mapper.MedicalRecordMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 门诊医生-历史看诊记录查询
 */
@RestController
@RequestMapping("/neudoc/history")
@CrossOrigin
public class HistoryController {

    @Autowired
    private MedicalRecordMapper medicalRecordMapper;

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private com.neuedu.hisweb.mapper.RegisterMapper registerMapper;

    /**
     * 历史病历记录
     */
    @GetMapping("/record")
    public JsonResult<List<Map<String, Object>>> getHistoryRecords(@RequestParam String caseNumber) {
        try {
            LambdaQueryWrapper<MedicalRecord> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MedicalRecord::getCaseNumber, caseNumber)
                   .orderByDesc(MedicalRecord::getId);
            List<MedicalRecord> list = medicalRecordMapper.selectList(wrapper);

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (MedicalRecord r : list) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", r.getId());
                map.put("readme", r.getReadme());
                map.put("present", r.getPresent());
                map.put("diagnosis", r.getDiagnosis());
                map.put("handling", r.getHandling());
                map.put("visitDate", "");
                resultList.add(map);
            }

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(resultList);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }

    /**
     * 历史检查记录
     */
    @GetMapping("/check")
    public JsonResult<List<Map<String, Object>>> getHistoryChecks(@RequestParam String caseNumber) {
        return queryHistoryCosts(caseNumber, 1);
    }

    /**
     * 历史检验记录
     */
    @GetMapping("/inspect")
    public JsonResult<List<Map<String, Object>>> getHistoryInspects(@RequestParam String caseNumber) {
        return queryHistoryCosts(caseNumber, 1);
    }

    /**
     * 历史处方记录
     */
    @GetMapping("/prescription")
    public JsonResult<List<Map<String, Object>>> getHistoryPrescriptions(@RequestParam String caseNumber) {
        return queryHistoryCosts(caseNumber, 2);
    }

    private JsonResult<List<Map<String, Object>>> queryHistoryCosts(String caseNumber, Integer itemType) {
        try {
            // 先根据病历号找到对应的挂号记录
            LambdaQueryWrapper<com.neuedu.hisweb.entity.Register> regWrapper = new LambdaQueryWrapper<>();
            regWrapper.eq(com.neuedu.hisweb.entity.Register::getCaseNumber, caseNumber)
                      .orderByDesc(com.neuedu.hisweb.entity.Register::getId);
            List<com.neuedu.hisweb.entity.Register> regList = registerMapper.selectList(regWrapper);

            List<Map<String, Object>> resultList = new ArrayList<>();
            if (regList != null && !regList.isEmpty()) {
                List<Integer> regIds = regList.stream().map(com.neuedu.hisweb.entity.Register::getId).toList();
                LambdaQueryWrapper<Patientcosts> wrapper = new LambdaQueryWrapper<>();
                wrapper.in(Patientcosts::getRegistID, regIds)
                       .eq(Patientcosts::getItemType, itemType)
                       .isNull(Patientcosts::getBackID)
                       .orderByDesc(Patientcosts::getCreatetime);
                List<Patientcosts> list = patientcostsMapper.selectList(wrapper);
                for (Patientcosts pc : list) {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("id", pc.getId());
                    map.put("registID", pc.getRegistID());
                    map.put("name", pc.getName());
                    map.put("itemName", pc.getName());
                    map.put("price", pc.getPrice());
                    map.put("amount", pc.getAmount());
                    map.put("createtime", pc.getCreatetime());
                    map.put("invoiceID", pc.getInvoiceID());
                    resultList.add(map);
                }
            }

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(resultList);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }
}
