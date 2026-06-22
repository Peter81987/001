package com.neuedu.hisweb.controller.neufinance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.neuedu.hisweb.entity.*;
import com.neuedu.hisweb.mapper.*;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 门诊财务管理：日结核对、科室工作量统计、医生工作量统计
 */
@RestController
@RequestMapping("/neufinance")
@CrossOrigin
public class FinanceController {

    @Autowired
    private InvoiceMapper invoiceMapper;

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    @Autowired
    private DepartmentMapper departmentMapper;

    @Autowired
    private com.neuedu.hisweb.mapper.UserMapper userMapper;

    // ===================== 门诊日结核对 =====================

    /**
     * 门诊日结核对：按日期范围统计收费汇总
     */
    @GetMapping("/daily")
    public JsonResult<Map<String, Object>> dailySettle(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            // 查询指定日期范围内的发票
            LambdaQueryWrapper<Invoice> wrapper = new LambdaQueryWrapper<>();
            if (startDate != null && !startDate.isEmpty()) {
                wrapper.ge(Invoice::getCreationTime, startDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                wrapper.le(Invoice::getCreationTime, endDate + " 23:59:59");
            }
            wrapper.eq(Invoice::getState, 3); // state=3 正常发票
            wrapper.orderByDesc(Invoice::getCreationTime);
            List<Invoice> invoices = invoiceMapper.selectList(wrapper);

            // 统计汇总
            double totalIncome = 0;
            double totalRefund = 0;
            int invoiceCount = 0;
            Map<Integer, Double> feeTypeMap = new LinkedHashMap<>(); // 按结算类型汇总

            for (Invoice inv : invoices) {
                invoiceCount++;
                double money = inv.getMoney() != null ? inv.getMoney() : 0;
                totalIncome += money;
                Integer feeType = inv.getFeeType() != null ? inv.getFeeType() : 0;
                feeTypeMap.merge(feeType, money, Double::sum);
            }

            // 查询退费金额（backID不为null的patientcosts）
            LambdaQueryWrapper<Patientcosts> refWrapper = new LambdaQueryWrapper<>();
            refWrapper.isNotNull(Patientcosts::getBackID);
            if (startDate != null && !startDate.isEmpty()) {
                refWrapper.ge(Patientcosts::getPayTime, startDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                refWrapper.le(Patientcosts::getPayTime, endDate + " 23:59:59");
            }
            List<Patientcosts> refundList = patientcostsMapper.selectList(refWrapper);
            for (Patientcosts pc : refundList) {
                double amt = (pc.getPrice() != null ? pc.getPrice() : 0)
                           * (pc.getAmount() != null ? pc.getAmount() : 0);
                totalRefund += Math.abs(amt);
            }

            // 明细列表（每张发票）
            Set<Integer> registIds = new HashSet<>();
            for (Invoice inv : invoices) if (inv.getRegistID() != null) registIds.add(inv.getRegistID());
            Map<Integer, Register> regMap = new HashMap<>();
            Map<Integer, MedicalCard> mcMap = new HashMap<>();
            if (!registIds.isEmpty()) {
                List<Register> regs = registerMapper.selectBatchIds(new ArrayList<>(registIds));
                for (Register r : regs) regMap.put(r.getId(), r);
                Set<Integer> mcIds = new HashSet<>();
                for (Register r : regs) if (r.getMedicalCardId() != null) mcIds.add(r.getMedicalCardId());
                if (!mcIds.isEmpty()) {
                    List<MedicalCard> mcs = medicalCardMapper.selectBatchIds(new ArrayList<>(mcIds));
                    for (MedicalCard mc : mcs) mcMap.put(mc.getId(), mc);
                }
            }

            List<Map<String, Object>> invoiceList = new ArrayList<>();
            for (Invoice inv : invoices) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", inv.getId());
                m.put("invoiceNum", inv.getInvoiceNum());
                m.put("money", inv.getMoney());
                m.put("feeType", inv.getFeeType());
                m.put("creationTime", inv.getCreationTime());
                Register reg = regMap.get(inv.getRegistID());
                m.put("caseNumber", reg != null ? reg.getCaseNumber() : "");
                MedicalCard mc = reg != null && reg.getMedicalCardId() != null ? mcMap.get(reg.getMedicalCardId()) : null;
                m.put("realName", mc != null ? mc.getRealname() : "");
                invoiceList.add(m);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("totalIncome", totalIncome);
            result.put("totalRefund", totalRefund);
            result.put("netIncome", totalIncome - totalRefund);
            result.put("invoiceCount", invoiceCount);
            result.put("feeTypeMap", feeTypeMap);
            result.put("invoiceList", invoiceList);

            JsonResult<Map<String, Object>> jr = new JsonResult<>();
            jr.setResult(true);
            jr.setData(result);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    // ===================== 科室工作量统计 =====================

    /**
     * 门诊科室工作量统计：按日期范围统计各科室挂号量、收费金额
     */
    @GetMapping("/dept/workload")
    public JsonResult<List<Map<String, Object>>> deptWorkload(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            // 查询日期范围内挂号记录
            LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
            if (startDate != null && !startDate.isEmpty()) {
                regWrapper.ge(Register::getVisitDate, startDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                regWrapper.le(Register::getVisitDate, endDate);
            }
            List<Register> registers = registerMapper.selectList(regWrapper);

            // 按科室分组
            Map<Integer, List<Register>> deptRegMap = new LinkedHashMap<>();
            for (Register r : registers) {
                Integer deptId = r.getDeptID();
                if (deptId == null) deptId = 0;
                deptRegMap.computeIfAbsent(deptId, k -> new ArrayList<>()).add(r);
            }

            // 查询所有科室名称
            List<Department> deptList = departmentMapper.selectList(null);
            Map<Integer, String> deptNameMap = new HashMap<>();
            for (Department d : deptList) deptNameMap.put(d.getId(), d.getDeptName());

            // 查询收费金额
            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<Integer, List<Register>> entry : deptRegMap.entrySet()) {
                Integer deptId = entry.getKey();
                List<Register> regList = entry.getValue();
                int registCount = regList.size();
                int completedCount = 0;
                double totalAmount = 0;

                List<Integer> regIds = new ArrayList<>();
                for (Register r : regList) {
                    regIds.add(r.getId());
                    if (r.getVisitState() != null && r.getVisitState() == 2) completedCount++;
                }

                if (!regIds.isEmpty()) {
                    LambdaQueryWrapper<Patientcosts> pcWrapper = new LambdaQueryWrapper<>();
                    pcWrapper.in(Patientcosts::getRegistID, regIds)
                             .gt(Patientcosts::getInvoiceID, 0)
                             .isNull(Patientcosts::getBackID);
                    List<Patientcosts> pcList = patientcostsMapper.selectList(pcWrapper);
                    for (Patientcosts pc : pcList) {
                        totalAmount += (pc.getPrice() != null ? pc.getPrice() : 0)
                                     * (pc.getAmount() != null ? pc.getAmount() : 0);
                    }
                }

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("deptId", deptId);
                row.put("deptName", deptNameMap.getOrDefault(deptId, "未知科室"));
                row.put("registCount", registCount);
                row.put("completedCount", completedCount);
                row.put("totalAmount", totalAmount);
                result.add(row);
            }

            // 按挂号量倒序
            result.sort((a, b) -> Integer.compare((Integer) b.get("registCount"), (Integer) a.get("registCount")));

            JsonResult<List<Map<String, Object>>> jr = new JsonResult<>();
            jr.setResult(true);
            jr.setData(result);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    // ===================== 医生工作量统计 =====================

    /**
     * 门诊医生工作量统计：按日期范围统计各医生看诊量、处方量、收费金额
     */
    @GetMapping("/doctor/workload")
    public JsonResult<List<Map<String, Object>>> doctorWorkload(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Integer deptId) {
        try {
            // 查询日期范围内挂号记录
            LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
            if (startDate != null && !startDate.isEmpty()) {
                regWrapper.ge(Register::getVisitDate, startDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                regWrapper.le(Register::getVisitDate, endDate);
            }
            if (deptId != null) {
                regWrapper.eq(Register::getDeptID, deptId);
            }
            // 只统计有分配医生的挂号
            regWrapper.isNotNull(Register::getUserID);
            List<Register> registers = registerMapper.selectList(regWrapper);

            // 按医生分组
            Map<Integer, List<Register>> doctorRegMap = new LinkedHashMap<>();
            for (Register r : registers) {
                Integer userId = r.getUserID();
                if (userId == null) continue;
                doctorRegMap.computeIfAbsent(userId, k -> new ArrayList<>()).add(r);
            }

            // 查询医生信息
            List<User> userList = userMapper.selectList(null);
            Map<Integer, User> userMap = new HashMap<>();
            for (User u : userList) userMap.put(u.getId(), u);

            // 查询科室名称
            List<Department> deptList = departmentMapper.selectList(null);
            Map<Integer, String> deptNameMap = new HashMap<>();
            for (Department d : deptList) deptNameMap.put(d.getId(), d.getDeptName());

            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<Integer, List<Register>> entry : doctorRegMap.entrySet()) {
                Integer userId = entry.getKey();
                List<Register> regList = entry.getValue();
                int totalCount = regList.size();
                int completedCount = 0;
                int prescriptionCount = 0;
                int checkCount = 0;
                double totalAmount = 0;

                List<Integer> regIds = new ArrayList<>();
                for (Register r : regList) {
                    regIds.add(r.getId());
                    if (r.getVisitState() != null && r.getVisitState() == 2) completedCount++;
                }

                if (!regIds.isEmpty()) {
                    LambdaQueryWrapper<Patientcosts> pcWrapper = new LambdaQueryWrapper<>();
                    pcWrapper.in(Patientcosts::getRegistID, regIds)
                             .gt(Patientcosts::getInvoiceID, 0)
                             .isNull(Patientcosts::getBackID);
                    List<Patientcosts> pcList = patientcostsMapper.selectList(pcWrapper);
                    for (Patientcosts pc : pcList) {
                        double amt = (pc.getPrice() != null ? pc.getPrice() : 0)
                                   * (pc.getAmount() != null ? pc.getAmount() : 0);
                        totalAmount += amt;
                        if (pc.getItemType() != null && pc.getItemType() == 2) {
                            prescriptionCount++;
                        } else {
                            checkCount++;
                        }
                    }
                }

                User user = userMap.get(userId);
                Integer userDeptId = user != null ? user.getDeptID() : null;

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("userId", userId);
                row.put("doctorName", user != null ? user.getRealName() : "未知");
                row.put("deptId", userDeptId);
                row.put("deptName", deptNameMap.getOrDefault(userDeptId, "未知科室"));
                row.put("totalCount", totalCount);
                row.put("completedCount", completedCount);
                row.put("prescriptionCount", prescriptionCount);
                row.put("checkCount", checkCount);
                row.put("totalAmount", totalAmount);
                result.add(row);
            }

            // 按看诊量倒序
            result.sort((a, b) -> Integer.compare((Integer) b.get("totalCount"), (Integer) a.get("totalCount")));

            JsonResult<List<Map<String, Object>>> jr = new JsonResult<>();
            jr.setResult(true);
            jr.setData(result);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }
}
