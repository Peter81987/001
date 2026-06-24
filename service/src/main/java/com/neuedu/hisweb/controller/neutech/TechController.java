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

    @Autowired
    private com.neuedu.hisweb.mapper.DepartmentMapper departmentMapper;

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
            @RequestParam(value = "deptID", required = false) Integer deptID) {

        try {
            // 0. keyword 过滤：先查询匹配的 registID
            Set<Integer> filteredRegistIds = null;
            if (keyword != null && !keyword.trim().isEmpty()) {
                filteredRegistIds = new HashSet<>();
                String kw = keyword.trim();

                // 按病历号精确匹配
                LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                regWrapper.eq(Register::getCaseNumber, kw);
                List<Register> regList = registerMapper.selectList(regWrapper);
                for (Register r : regList) {
                    filteredRegistIds.add(r.getId());
                }

                // 按姓名模糊匹配（通过 MedicalCard 关联）
                LambdaQueryWrapper<MedicalCard> mcWrapper = new LambdaQueryWrapper<>();
                mcWrapper.like(MedicalCard::getRealname, kw);
                List<MedicalCard> mcList = medicalCardMapper.selectList(mcWrapper);
                if (mcList != null && !mcList.isEmpty()) {
                    List<Integer> mcIds = new ArrayList<>();
                    for (MedicalCard mc : mcList) {
                        mcIds.add(mc.getId());
                    }
                    LambdaQueryWrapper<Register> regWrapper2 = new LambdaQueryWrapper<>();
                    regWrapper2.in(Register::getMedicalCardId, mcIds);
                    List<Register> regList2 = registerMapper.selectList(regWrapper2);
                    for (Register r : regList2) {
                        filteredRegistIds.add(r.getId());
                    }
                }

                if (filteredRegistIds.isEmpty()) {
                    Page<Map<String, Object>> emptyPage = Page.of(pn, count);
                    emptyPage.setTotal(0);
                    return new JsonResult<>(emptyPage);
                }
            }

            System.out.println("[TechController] 查询参数: recordType=" + recordType + ", state=" + state + ", deptID=" + deptID + ", keyword=" + keyword + ", filteredRegistIds=" + filteredRegistIds);

            // 2. 查询 checkapply
            LambdaQueryWrapper<Checkapply> caWrapper = new LambdaQueryWrapper<>();
            // 始终按 recordType 过滤，确保检查/检验/处置三个tab分别显示对应类型
            caWrapper.eq(Checkapply::getRecordType, recordType);

            // 如果传了有效的 deptID，则额外通过 fmeditem 关联过滤科室
            if (deptID != null && deptID > 0) {
                // 查询本部门该类型的所有 fmeditem ID
                int fmeditemRecordType = recordType == 1 ? 178 : (recordType == 2 ? 179 : 180);
                LambdaQueryWrapper<Fmeditem> fWrapper = new LambdaQueryWrapper<>();
                fWrapper.eq(Fmeditem::getRecordType, fmeditemRecordType)
                        .eq(Fmeditem::getDelMark, 1)
                        .eq(Fmeditem::getDeptID, deptID);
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
                caWrapper.in(Checkapply::getItemID, itemIds);
            }
            // 否则：deptID为空或<=0时，只按 recordType 过滤，不再关联 fmeditem 按科室隔离
            if (state != null) {
                caWrapper.eq(Checkapply::getState, state);
            }
            // 应用 keyword 过滤的 registID
            if (filteredRegistIds != null && !filteredRegistIds.isEmpty()) {
                caWrapper.in(Checkapply::getRegistID, new ArrayList<>(filteredRegistIds));
            }
            caWrapper.orderByDesc(Checkapply::getCreationTime);

            Page<Checkapply> page = Page.of(pn, count);
            Page<Checkapply> resultPage = checkapplyService.page(page, caWrapper);
            System.out.println("[TechController] 查询结果: total=" + resultPage.getTotal() + ", records=" + resultPage.getRecords().size());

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

    /**
     * 医技医生个人工作量统计
     */
    @GetMapping("/workload")
    public JsonResult<List<Map<String, Object>>> getWorkload(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            User user = UserUtils.getLoginUser();
            Integer userId = null;
            String userName = "";
            Integer deptId = null;
            String deptName = "";
            if (user != null) {
                userId = user.getId();
                userName = user.getRealName();
                deptId = user.getDeptID();
                if (deptId != null) {
                    Department dept = departmentMapper.selectById(deptId);
                    if (dept != null) {
                        deptName = dept.getDeptName();
                    } else {
                        deptName = "科室ID:" + deptId;
                    }
                }
            }

            int checkCount = 0;   // 检查执行量
            int inspectCount = 0; // 检验执行量
            int treatCount = 0;   // 处置执行量

            System.out.println("[工作量统计] 当前医生ID: " + userId + ", 姓名: " + userName);

            if (userId != null) {
                // 使用 final 变量避免 lambda 表达式编译错误
                final Integer currentUserId = userId;
                
                // 查询该医生执行的 checkapply 记录
                // 条件：checkOperID = 当前医生ID 或 resultOperID = 当前医生ID
                // 状态：state=3 已执行或 state=4 已完成
                LambdaQueryWrapper<Checkapply> caWrapper = new LambdaQueryWrapper<>();
                caWrapper.and(w -> w.eq(Checkapply::getCheckOperID, currentUserId)
                                     .or().eq(Checkapply::getResultOperID, currentUserId));
                caWrapper.in(Checkapply::getState, Arrays.asList(3, 4)); // 已执行或已完成
                
                // 时间过滤：使用 final 变量避免 lambda 表达式编译错误
                final String start = startDate;
                final String end = endDate;
                if (start != null && !start.isEmpty() && end != null && !end.isEmpty()) {
                    // 使用 checkTime 或 resultTime 作为时间过滤
                    caWrapper.and(w -> w.ge(Checkapply::getCheckTime, start + " 00:00:00")
                                         .or().ge(Checkapply::getResultTime, start + " 00:00:00"));
                    caWrapper.and(w -> w.le(Checkapply::getCheckTime, end + " 23:59:59")
                                         .or().le(Checkapply::getResultTime, end + " 23:59:59"));
                }
                
                List<Checkapply> caList = checkapplyService.list(caWrapper);
                System.out.println("[工作量统计] 查询到记录数: " + caList.size());
                
                // 打印前3条记录的详细信息
                for (int i = 0; i < Math.min(3, caList.size()); i++) {
                    Checkapply ca = caList.get(i);
                    System.out.println("[工作量统计] 记录" + (i+1) + ": ID=" + ca.getId() 
                        + ", checkOperID=" + ca.getCheckOperID() 
                        + ", resultOperID=" + ca.getResultOperID()
                        + ", state=" + ca.getState()
                        + ", recordType=" + ca.getRecordType()
                        + ", name=" + ca.getName());
                }
                
                for (Checkapply ca : caList) {
                    Integer recordType = ca.getRecordType();
                    if (recordType != null) {
                        if (recordType == 1) {
                            checkCount++;    // 检查
                        } else if (recordType == 2) {
                            inspectCount++;  // 检验
                        } else if (recordType == 3) {
                            treatCount++;    // 处置
                        }
                    }
                }
                
                System.out.println("[工作量统计] 最终统计: 检查=" + checkCount + ", 检验=" + inspectCount + ", 处置=" + treatCount);
            } else {
                System.out.println("[工作量统计] 警告: userId 为 null");
            }

            List<Map<String, Object>> list = new ArrayList<>();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("doctorName", userName != null ? userName : "未知医生");
            map.put("deptName", deptName != null ? deptName : "未知科室");
            map.put("checkCount", checkCount);
            map.put("inspectCount", inspectCount);
            map.put("treatCount", treatCount);
            list.add(map);

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(list);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }
}
