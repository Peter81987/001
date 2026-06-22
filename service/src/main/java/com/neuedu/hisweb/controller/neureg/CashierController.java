package com.neuedu.hisweb.controller.neureg;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.neuedu.hisweb.entity.*;
import com.neuedu.hisweb.mapper.*;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 收费员日结：统计当前收费员本日收费情况
 */
@RestController
@RequestMapping("/cashier")
@CrossOrigin
public class CashierController {

    @Autowired
    private InvoiceMapper invoiceMapper;

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    /**
     * 收费员日结查询
     * @param date 日期（不传则默认当日）
     */
    @GetMapping("/daily")
    public JsonResult<Map<String, Object>> dailySettle(
            @RequestParam(required = false) String date) {
        try {
            // 获取当前登录收费员
            User loginUser = UserUtils.getLoginUser();
            Integer userId = loginUser != null ? loginUser.getId() : null;
            String userName = loginUser != null ? loginUser.getRealName() : "";

            // 默认今日
            if (date == null || date.trim().isEmpty()) {
                date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new Date());
            }

            // 查询该收费员当日发票
            LambdaQueryWrapper<Invoice> wrapper = new LambdaQueryWrapper<>();
            if (userId != null) {
                wrapper.eq(Invoice::getUserID, userId);
            }
            wrapper.ge(Invoice::getCreationTime, date + " 00:00:00")
                   .le(Invoice::getCreationTime, date + " 23:59:59");
            wrapper.orderByDesc(Invoice::getCreationTime);
            List<Invoice> invoices = invoiceMapper.selectList(wrapper);

            double totalIncome = 0;
            double normalIncome = 0;
            double voidAmount = 0;
            int invoiceCount = 0;
            int voidCount = 0;

            // 关联患者信息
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
                double money = inv.getMoney() != null ? inv.getMoney() : 0;
                if (inv.getState() != null && inv.getState() == 3) {
                    invoiceCount++;
                    normalIncome += money;
                    totalIncome += money;
                } else if (inv.getState() != null && (inv.getState() == 7)) {
                    voidCount++;
                    voidAmount += money;
                }

                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", inv.getId());
                m.put("invoiceNum", inv.getInvoiceNum());
                m.put("money", money);
                m.put("state", inv.getState());
                m.put("feeType", inv.getFeeType());
                m.put("creationTime", inv.getCreationTime());
                Register reg = regMap.get(inv.getRegistID());
                m.put("caseNumber", reg != null ? reg.getCaseNumber() : "");
                MedicalCard mc = reg != null && reg.getMedicalCardId() != null ? mcMap.get(reg.getMedicalCardId()) : null;
                m.put("realName", mc != null ? mc.getRealname() : "");
                invoiceList.add(m);
            }

            // 查询当日退款金额
            double refundAmount = 0;
            LambdaQueryWrapper<Patientcosts> refWrapper = new LambdaQueryWrapper<>();
            refWrapper.isNotNull(Patientcosts::getBackID);
            if (userId != null) refWrapper.eq(Patientcosts::getRegisterID, userId);
            refWrapper.ge(Patientcosts::getPayTime, date + " 00:00:00")
                      .le(Patientcosts::getPayTime, date + " 23:59:59");
            List<Patientcosts> refundList = patientcostsMapper.selectList(refWrapper);
            for (Patientcosts pc : refundList) {
                double amt = (pc.getPrice() != null ? pc.getPrice() : 0)
                           * Math.abs(pc.getAmount() != null ? pc.getAmount() : 0);
                refundAmount += amt;
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("date", date);
            result.put("cashierName", userName);
            result.put("invoiceCount", invoiceCount);
            result.put("totalIncome", normalIncome);
            result.put("refundAmount", refundAmount);
            result.put("netIncome", normalIncome - refundAmount);
            result.put("voidCount", voidCount);
            result.put("voidAmount", voidAmount);
            result.put("invoiceList", invoiceList);

            JsonResult<Map<String, Object>> jr = new JsonResult<>();
            jr.setResult(true);
            jr.setData(result);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 患者费用查询：按病历号查询患者所有费用记录
     */
    @GetMapping("/patient/costs")
    public JsonResult<Map<String, Object>> patientCosts(
            @RequestParam(required = false) String caseNumber,
            @RequestParam(required = false) String realName) {
        try {
            List<Register> registers = new ArrayList<>();

            if (caseNumber != null && !caseNumber.trim().isEmpty()) {
                LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                regWrapper.eq(Register::getCaseNumber, caseNumber.trim())
                          .orderByDesc(Register::getId);
                registers = registerMapper.selectList(regWrapper);
            } else if (realName != null && !realName.trim().isEmpty()) {
                // 按姓名查就诊卡
                LambdaQueryWrapper<MedicalCard> mcWrapper = new LambdaQueryWrapper<>();
                mcWrapper.like(MedicalCard::getRealname, realName.trim());
                List<MedicalCard> mcs = medicalCardMapper.selectList(mcWrapper);
                if (!mcs.isEmpty()) {
                    List<Integer> mcIds = new ArrayList<>();
                    for (MedicalCard mc : mcs) mcIds.add(mc.getId());
                    LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                    regWrapper.in(Register::getMedicalCardId, mcIds)
                              .orderByDesc(Register::getId);
                    registers = registerMapper.selectList(regWrapper);
                }
            }

            if (registers.isEmpty()) {
                JsonResult<Map<String, Object>> jr = new JsonResult<>();
                jr.setResult(false);
                jr.setErrMsg("未找到相关挂号记录");
                return jr;
            }

            // 获取最近一次挂号
            Register reg = registers.get(0);
            MedicalCard mc = reg.getMedicalCardId() != null ? medicalCardMapper.selectById(reg.getMedicalCardId()) : null;

            // 查询该挂号的所有费用（含退费记录）
            LambdaQueryWrapper<Patientcosts> pcWrapper = new LambdaQueryWrapper<>();
            pcWrapper.eq(Patientcosts::getRegistID, reg.getId())
                     .orderByDesc(Patientcosts::getCreatetime);
            List<Patientcosts> allCosts = patientcostsMapper.selectList(pcWrapper);

            double totalPaid = 0;
            double totalRefund = 0;
            for (Patientcosts pc : allCosts) {
                double amt = (pc.getPrice() != null ? pc.getPrice() : 0)
                           * (pc.getAmount() != null ? pc.getAmount() : 0);
                if (pc.getInvoiceID() != null && pc.getInvoiceID() > 0) {
                    if (pc.getBackID() == null) {
                        totalPaid += amt;
                    } else {
                        totalRefund += Math.abs(amt);
                    }
                }
            }

            Map<String, Object> patientInfo = new LinkedHashMap<>();
            patientInfo.put("caseNumber", reg.getCaseNumber());
            patientInfo.put("realName", mc != null ? mc.getRealname() : "");
            patientInfo.put("gender", mc != null ? mc.getGender() : "");
            patientInfo.put("age", reg.getAge());
            patientInfo.put("visitDate", reg.getVisitDate());
            patientInfo.put("registID", reg.getId());

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("patientInfo", patientInfo);
            result.put("costsList", allCosts);
            result.put("totalPaid", totalPaid);
            result.put("totalRefund", totalRefund);
            result.put("netAmount", totalPaid - totalRefund);

            JsonResult<Map<String, Object>> jr = new JsonResult<>();
            jr.setResult(true);
            jr.setData(result);
            return jr;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }
}
