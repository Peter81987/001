package com.neuedu.hisweb.controller.neutech;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.*;
import com.neuedu.hisweb.mapper.MedicalCardMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.service.ICheckapplyService;
import com.neuedu.hisweb.service.IFmeditemService;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/tech")
@CrossOrigin
public class TechController {

    @Autowired
    private ICheckapplyService checkapplyService;

    @Autowired
    private IFmeditemService fmeditemService;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    /**
     * 查询本科室的检查/检验/处置申请列表
     */
    @GetMapping("/list")
    public JsonResult<Page<Map<String, Object>>> list(
            @RequestParam(value = "pn", defaultValue = "1") Integer pn,
            @RequestParam(value = "count", defaultValue = "10") Integer count,
            @RequestParam(value = "recordType") Integer recordType,
            @RequestParam(value = "state", required = false) Integer state,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "deptID") Integer deptID) {

        try {
            // 1. 查询本部门该类型的所有 fmeditem ID
            // fmeditem 的 RecordType 存的是 constantitem ID: 178=检查,179=检验,180=处置
            // 前端传入的 recordType: 1=检查,2=检验,3=处置，需要映射
            int fmeditemRecordType = recordType == 1 ? 178 : (recordType == 2 ? 179 : 180);
            LambdaQueryWrapper<Fmeditem> fWrapper = new LambdaQueryWrapper<>();
            fWrapper.eq(Fmeditem::getDeptID, deptID)
                    .eq(Fmeditem::getRecordType, fmeditemRecordType)
                    .eq(Fmeditem::getDelMark, 1);
            List<Fmeditem> fmeditems = fmeditemService.list(fWrapper);
            if (fmeditems == null || fmeditems.isEmpty()) {
                Page<Map<String, Object>> emptyPage = Page.of(pn, count);
                emptyPage.setTotal(0);
                return new JsonResult<>(emptyPage);
            }
            List<Integer> itemIds = new ArrayList<>();
            for (Fmeditem f : fmeditems) {
                itemIds.add(f.getId());
            }

            // 2. 查询 checkapply
            LambdaQueryWrapper<Checkapply> caWrapper = new LambdaQueryWrapper<>();
            caWrapper.in(Checkapply::getItemID, itemIds)
                    .eq(Checkapply::getRecordType, recordType);
            if (state != null) {
                caWrapper.eq(Checkapply::getState, state);
            }
            caWrapper.orderByDesc(Checkapply::getCreationTime);

            Page<Checkapply> page = Page.of(pn, count);
            Page<Checkapply> resultPage = checkapplyService.page(page, caWrapper);

            // 3. 关联 register 获取病历号和 medicalCardId
            Set<Integer> registIdSet = new HashSet<>();
            for (Checkapply ca : resultPage.getRecords()) {
                registIdSet.add(ca.getRegistID());
            }
            Map<Integer, Register> registerMap = new HashMap<>();
            if (!registIdSet.isEmpty()) {
                List<Register> registers = registerMapper.selectBatchIds(new ArrayList<>(registIdSet));
                for (Register r : registers) {
                    registerMap.put(r.getId(), r);
                }
            }

            // 4. 关联 MedicalCard 获取患者姓名、性别等信息
            Set<Integer> medicalCardIdSet = new HashSet<>();
            for (Register r : registerMap.values()) {
                if (r.getMedicalCardId() != null) {
                    medicalCardIdSet.add(r.getMedicalCardId());
                }
            }
            Map<Integer, MedicalCard> medicalCardMap = new HashMap<>();
            if (!medicalCardIdSet.isEmpty()) {
                List<MedicalCard> medicalCards = medicalCardMapper.selectBatchIds(new ArrayList<>(medicalCardIdSet));
                for (MedicalCard mc : medicalCards) {
                    medicalCardMap.put(mc.getId(), mc);
                }
            }

            // 5. 组装返回数据
            List<Map<String, Object>> records = new ArrayList<>();
            for (Checkapply ca : resultPage.getRecords()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", ca.getId());
                map.put("medicalID", ca.getMedicalID());
                map.put("registID", ca.getRegistID());
                map.put("itemID", ca.getItemID());
                map.put("name", ca.getName());
                map.put("objective", ca.getObjective());
                map.put("position", ca.getPosition());
                map.put("isUrgent", ca.getIsUrgent());
                map.put("num", ca.getNum());
                map.put("creationTime", ca.getCreationTime());
                map.put("doctorID", ca.getDoctorID());
                map.put("checkOperID", ca.getCheckOperID());
                map.put("resultOperID", ca.getResultOperID());
                map.put("checkTime", ca.getCheckTime());
                map.put("result", ca.getResult());
                map.put("resultTime", ca.getResultTime());
                map.put("state", ca.getState());
                map.put("recordType", ca.getRecordType());

                Register reg = registerMap.get(ca.getRegistID());
                if (reg != null) {
                    map.put("caseNumber", reg.getCaseNumber() != null ? reg.getCaseNumber() : "");
                    map.put("age", reg.getAge() != null ? reg.getAge() : "");
                    map.put("ageType", reg.getAgeType() != null ? reg.getAgeType() : "");
                    // 从 MedicalCard 获取姓名和性别
                    MedicalCard mc = reg.getMedicalCardId() != null ? medicalCardMap.get(reg.getMedicalCardId()) : null;
                    if (mc != null) {
                        map.put("realName", mc.getRealname() != null ? mc.getRealname() : "");
                        map.put("gender", mc.getGender() != null ? mc.getGender().toString() : "");
                    } else {
                        map.put("realName", "");
                        map.put("gender", "");
                    }
                } else {
                    map.put("caseNumber", "");
                    map.put("realName", "");
                    map.put("gender", "");
                    map.put("age", "");
                    map.put("ageType", "");
                }
                records.add(map);
            }

            Page<Map<String, Object>> voPage = Page.of(pn, count);
            voPage.setRecords(records);
            voPage.setTotal(resultPage.getTotal());
            voPage.setPages(resultPage.getPages());
            voPage.setCurrent(resultPage.getCurrent());

            return new JsonResult<>(voPage);
        } catch (Exception e) {
            e.printStackTrace();
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 执行确认（登记）
     */
    @PostMapping("/execute")
    public JsonResult<String> execute(@RequestParam Integer id) {
        try {
            Checkapply ca = checkapplyService.getById(id);
            if (ca == null) {
                return new JsonResult<>("记录不存在");
            }
            if (ca.getState() == null || ca.getState() != 2) {
                return new JsonResult<>("只有已缴费的项目才能执行确认");
            }

            User user = UserUtils.getLoginUser();
            Integer userId = user != null ? user.getId() : null;

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            ca.setState(3);
            ca.setCheckOperID(userId);
            ca.setCheckTime(df.format(new Date()));
            checkapplyService.updateById(ca);

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("执行确认成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("执行确认失败：" + e.getMessage());
        }
    }

    /**
     * 取消执行
     */
    @PostMapping("/cancel")
    public JsonResult<String> cancel(@RequestParam Integer id) {
        try {
            Checkapply ca = checkapplyService.getById(id);
            if (ca == null) {
                return new JsonResult<>("记录不存在");
            }
            if (ca.getState() != null && ca.getState() == 4) {
                return new JsonResult<>("已录入结果的项目不能取消");
            }

            ca.setState(5);
            checkapplyService.updateById(ca);

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("取消执行成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("取消执行失败：" + e.getMessage());
        }
    }

    /**
     * 结果录入
     */
    @PostMapping("/result")
    public JsonResult<String> result(@RequestParam Integer id, @RequestParam String resultText) {
        try {
            Checkapply ca = checkapplyService.getById(id);
            if (ca == null) {
                return new JsonResult<>("记录不存在");
            }
            if (ca.getState() == null || ca.getState() != 3) {
                return new JsonResult<>("只有已执行的项目才能录入结果");
            }

            User user = UserUtils.getLoginUser();
            Integer userId = user != null ? user.getId() : null;

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            ca.setState(4);
            ca.setResult(resultText);
            ca.setResultOperID(userId);
            ca.setResultTime(df.format(new Date()));
            checkapplyService.updateById(ca);

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("结果录入成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("结果录入失败：" + e.getMessage());
        }
    }
}
