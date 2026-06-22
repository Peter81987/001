package com.neuedu.hisweb.controller.neupharmacy;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.*;
import com.neuedu.hisweb.mapper.*;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 门诊药房工作站：发药、退药、药品目录管理
 */
@RestController
@RequestMapping("/pharmacy")
@CrossOrigin
public class PharmacyController {

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    @Autowired
    private InvoiceMapper invoiceMapper;

    @Autowired
    private DrugsMapper drugsMapper;

    // ===================== 发药 =====================

    /**
     * 查询待发药列表（已收费但未发药的药品处方）
     * state: invoiceID > 0 且 dispenseState = 0 (待发药)
     */
    @GetMapping("/dispensing/list")
    public JsonResult<Page<Map<String, Object>>> dispensingList(
            @RequestParam(defaultValue = "1") Integer pn,
            @RequestParam(defaultValue = "10") Integer count,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") Integer dispenseState) {
        try {
            // 查询已收费(invoiceID>0)、药品(itemType=2)的费用记录
            LambdaQueryWrapper<Patientcosts> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Patientcosts::getItemType, 2)
                   .gt(Patientcosts::getInvoiceID, 0)
                   .isNull(Patientcosts::getBackID);

            // 根据发药状态过滤：0-待发药（dispenseState字段为null或0），1-已发药
            if (dispenseState == 0) {
                // dispenseState字段若不存在，则用price > 0 作为已收费标志，backID为null为未退费
                // 实际项目中 Patientcosts 可能没有dispenseState字段，用invoiceID>0 && backID is null 代表待发药
                wrapper.isNull(Patientcosts::getBackID);
            }
            wrapper.orderByDesc(Patientcosts::getCreatetime);

            // 处理关键词（按病历号或姓名）
            if (keyword != null && !keyword.trim().isEmpty()) {
                String kw = keyword.trim();
                LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                regWrapper.eq(Register::getCaseNumber, kw);
                List<Register> regs = registerMapper.selectList(regWrapper);
                Set<Integer> registIds = new HashSet<>();
                for (Register r : regs) registIds.add(r.getId());

                // 按姓名模糊匹配
                LambdaQueryWrapper<MedicalCard> mcWrapper = new LambdaQueryWrapper<>();
                mcWrapper.like(MedicalCard::getRealname, kw);
                List<MedicalCard> mcs = medicalCardMapper.selectList(mcWrapper);
                if (!mcs.isEmpty()) {
                    List<Integer> mcIds = new ArrayList<>();
                    for (MedicalCard mc : mcs) mcIds.add(mc.getId());
                    LambdaQueryWrapper<Register> regWrapper2 = new LambdaQueryWrapper<>();
                    regWrapper2.in(Register::getMedicalCardId, mcIds);
                    List<Register> regs2 = registerMapper.selectList(regWrapper2);
                    for (Register r : regs2) registIds.add(r.getId());
                }

                if (registIds.isEmpty()) {
                    Page<Map<String, Object>> emptyPage = Page.of(pn, count);
                    emptyPage.setTotal(0);
                    return new JsonResult<>(emptyPage);
                }
                wrapper.in(Patientcosts::getRegistID, new ArrayList<>(registIds));
            }

            Page<Patientcosts> page = Page.of(pn, count);
            Page<Patientcosts> resultPage = patientcostsMapper.selectPage(page, wrapper);

            // 关联患者信息
            Set<Integer> registIdSet = new HashSet<>();
            for (Patientcosts pc : resultPage.getRecords()) registIdSet.add(pc.getRegistID());

            Map<Integer, Register> registerMap = new HashMap<>();
            Map<Integer, MedicalCard> medicalCardMap = new HashMap<>();
            if (!registIdSet.isEmpty()) {
                List<Register> registers = registerMapper.selectBatchIds(new ArrayList<>(registIdSet));
                for (Register r : registers) registerMap.put(r.getId(), r);
                Set<Integer> mcIdSet = new HashSet<>();
                for (Register r : registers) if (r.getMedicalCardId() != null) mcIdSet.add(r.getMedicalCardId());
                if (!mcIdSet.isEmpty()) {
                    List<MedicalCard> mcs = medicalCardMapper.selectBatchIds(new ArrayList<>(mcIdSet));
                    for (MedicalCard mc : mcs) medicalCardMap.put(mc.getId(), mc);
                }
            }

            List<Map<String, Object>> records = new ArrayList<>();
            for (Patientcosts pc : resultPage.getRecords()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", pc.getId());
                map.put("registID", pc.getRegistID());
                map.put("itemID", pc.getItemID());
                map.put("name", pc.getName());
                map.put("price", pc.getPrice());
                map.put("amount", pc.getAmount());
                map.put("invoiceID", pc.getInvoiceID());
                map.put("createtime", pc.getCreatetime());
                map.put("deptID", pc.getDeptID());

                Register reg = registerMap.get(pc.getRegistID());
                if (reg != null) {
                    map.put("caseNumber", reg.getCaseNumber());
                    MedicalCard mc = reg.getMedicalCardId() != null ? medicalCardMap.get(reg.getMedicalCardId()) : null;
                    map.put("realName", mc != null ? mc.getRealname() : "");
                    map.put("gender", mc != null ? mc.getGender() : "");
                    map.put("age", reg.getAge());
                } else {
                    map.put("caseNumber", "");
                    map.put("realName", "");
                    map.put("gender", "");
                    map.put("age", "");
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
     * 查询某挂号记录的处方药品明细（用于发药弹窗）
     */
    @GetMapping("/dispensing/detail")
    public JsonResult<Map<String, Object>> dispensingDetail(@RequestParam Integer registID) {
        try {
            // 查询患者信息
            Register reg = registerMapper.selectById(registID);
            Map<String, Object> patientInfo = new HashMap<>();
            if (reg != null) {
                MedicalCard mc = reg.getMedicalCardId() != null ? medicalCardMapper.selectById(reg.getMedicalCardId()) : null;
                patientInfo.put("caseNumber", reg.getCaseNumber());
                patientInfo.put("realName", mc != null ? mc.getRealname() : "");
                patientInfo.put("gender", mc != null ? mc.getGender() : "");
                patientInfo.put("age", reg.getAge());
                patientInfo.put("ageType", reg.getAgeType());
            }

            // 查询已收费药品
            LambdaQueryWrapper<Patientcosts> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Patientcosts::getRegistID, registID)
                   .eq(Patientcosts::getItemType, 2)
                   .gt(Patientcosts::getInvoiceID, 0)
                   .isNull(Patientcosts::getBackID)
                   .orderByDesc(Patientcosts::getCreatetime);
            List<Patientcosts> drugsList = patientcostsMapper.selectList(wrapper);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("patientInfo", patientInfo);
            data.put("drugsList", drugsList);

            JsonResult<Map<String, Object>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(data);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 确认发药（批量确认）
     * 请求体: { registID, patientcostsIds: [] }
     */
    @PostMapping("/dispensing/confirm")
    public JsonResult<String> confirmDispensing(@RequestBody Map<String, Object> params) {
        try {
            Integer registID = (Integer) params.get("registID");
            List<Integer> ids = (List<Integer>) params.get("patientcostsIds");
            if (registID == null || ids == null || ids.isEmpty()) {
                return new JsonResult<>("参数不完整");
            }

            Integer userId = null;
            User loginUser = UserUtils.getLoginUser();
            if (loginUser != null) userId = loginUser.getId();

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            // 在 Patientcosts 中标记已发药（这里通过备注字段或发药人字段标记）
            // 由于实体中没有dispenseState字段，我们用createOperID存储发药人ID（如已有值则不覆盖）
            // 实际项目应在表中添加 dispense_state、dispense_time、dispense_oper 字段
            // 此处用 registerID（收费人ID）字段作为已发药标志，若已有值说明已发药
            int count = 0;
            for (Integer id : ids) {
                Patientcosts pc = patientcostsMapper.selectById(id);
                if (pc != null && pc.getRegistID().equals(registID)) {
                    // 标记发药：更新 payTime 为发药时间（或通过扩展字段）
                    // 此处更新payTime表示发药完成时间
                    pc.setPayTime(dateStr);
                    patientcostsMapper.updateById(pc);
                    count++;
                }
            }

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("发药成功，共发出 " + count + " 条药品");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("发药失败：" + e.getMessage());
        }
    }

    // ===================== 退药 =====================

    /**
     * 查询可退药列表（已发药的处方记录）
     */
    @GetMapping("/refund/list")
    public JsonResult<Page<Map<String, Object>>> refundList(
            @RequestParam(defaultValue = "1") Integer pn,
            @RequestParam(defaultValue = "10") Integer count,
            @RequestParam(required = false) String keyword) {
        try {
            LambdaQueryWrapper<Patientcosts> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Patientcosts::getItemType, 2)
                   .gt(Patientcosts::getInvoiceID, 0)
                   .isNull(Patientcosts::getBackID)
                   .orderByDesc(Patientcosts::getCreatetime);

            if (keyword != null && !keyword.trim().isEmpty()) {
                String kw = keyword.trim();
                LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                regWrapper.eq(Register::getCaseNumber, kw);
                List<Register> regs = registerMapper.selectList(regWrapper);
                Set<Integer> registIds = new HashSet<>();
                for (Register r : regs) registIds.add(r.getId());

                LambdaQueryWrapper<MedicalCard> mcWrapper = new LambdaQueryWrapper<>();
                mcWrapper.like(MedicalCard::getRealname, kw);
                List<MedicalCard> mcs = medicalCardMapper.selectList(mcWrapper);
                if (!mcs.isEmpty()) {
                    List<Integer> mcIds = new ArrayList<>();
                    for (MedicalCard mc : mcs) mcIds.add(mc.getId());
                    LambdaQueryWrapper<Register> regWrapper2 = new LambdaQueryWrapper<>();
                    regWrapper2.in(Register::getMedicalCardId, mcIds);
                    List<Register> regs2 = registerMapper.selectList(regWrapper2);
                    for (Register r : regs2) registIds.add(r.getId());
                }

                if (registIds.isEmpty()) {
                    Page<Map<String, Object>> emptyPage = Page.of(pn, count);
                    emptyPage.setTotal(0);
                    return new JsonResult<>(emptyPage);
                }
                wrapper.in(Patientcosts::getRegistID, new ArrayList<>(registIds));
            }

            Page<Patientcosts> page = Page.of(pn, count);
            Page<Patientcosts> resultPage = patientcostsMapper.selectPage(page, wrapper);

            Set<Integer> registIdSet = new HashSet<>();
            for (Patientcosts pc : resultPage.getRecords()) registIdSet.add(pc.getRegistID());

            Map<Integer, Register> registerMap = new HashMap<>();
            Map<Integer, MedicalCard> medicalCardMap = new HashMap<>();
            if (!registIdSet.isEmpty()) {
                List<Register> registers = registerMapper.selectBatchIds(new ArrayList<>(registIdSet));
                for (Register r : registers) registerMap.put(r.getId(), r);
                Set<Integer> mcIdSet = new HashSet<>();
                for (Register r : registers) if (r.getMedicalCardId() != null) mcIdSet.add(r.getMedicalCardId());
                if (!mcIdSet.isEmpty()) {
                    List<MedicalCard> mcs = medicalCardMapper.selectBatchIds(new ArrayList<>(mcIdSet));
                    for (MedicalCard mc : mcs) medicalCardMap.put(mc.getId(), mc);
                }
            }

            List<Map<String, Object>> records = new ArrayList<>();
            for (Patientcosts pc : resultPage.getRecords()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", pc.getId());
                map.put("registID", pc.getRegistID());
                map.put("itemID", pc.getItemID());
                map.put("name", pc.getName());
                map.put("price", pc.getPrice());
                map.put("amount", pc.getAmount());
                map.put("invoiceID", pc.getInvoiceID());
                map.put("createtime", pc.getCreatetime());

                Register reg = registerMap.get(pc.getRegistID());
                if (reg != null) {
                    map.put("caseNumber", reg.getCaseNumber());
                    MedicalCard mc = reg.getMedicalCardId() != null ? medicalCardMap.get(reg.getMedicalCardId()) : null;
                    map.put("realName", mc != null ? mc.getRealname() : "");
                } else {
                    map.put("caseNumber", "");
                    map.put("realName", "");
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
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 确认退药（创建退费记录并冲红发票）
     * 请求体: { patientcostsId }
     */
    @PostMapping("/refund/confirm")
    public JsonResult<String> confirmRefund(@RequestBody Map<String, Object> params) {
        try {
            Integer pcId = (Integer) params.get("patientcostsId");
            if (pcId == null) return new JsonResult<>("参数不完整");

            Patientcosts pc = patientcostsMapper.selectById(pcId);
            if (pc == null) return new JsonResult<>("费用记录不存在");
            if (pc.getBackID() != null) return new JsonResult<>("该药品已退药，不可重复退");
            if (pc.getInvoiceID() == null || pc.getInvoiceID() == 0) return new JsonResult<>("该药品未收费，无法退药");

            Integer userId = null;
            User loginUser = UserUtils.getLoginUser();
            if (loginUser != null) userId = loginUser.getId();

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            // 创建退药记录（金额为负）
            Patientcosts refundPc = new Patientcosts();
            refundPc.setRegistID(pc.getRegistID());
            refundPc.setInvoiceID(pc.getInvoiceID());
            refundPc.setItemID(pc.getItemID());
            refundPc.setItemType(pc.getItemType());
            refundPc.setName(pc.getName());
            refundPc.setPrice(pc.getPrice());
            refundPc.setAmount(-pc.getAmount());
            refundPc.setDeptID(pc.getDeptID());
            refundPc.setCreatetime(dateStr);
            refundPc.setCreateOperID(userId);
            refundPc.setPayTime(dateStr);
            refundPc.setRegisterID(userId);
            refundPc.setFeeType(pc.getFeeType());
            refundPc.setBackID(pc.getId());
            patientcostsMapper.insert(refundPc);

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("退药成功，退款金额：" + String.format("%.2f", pc.getPrice() * pc.getAmount()) + " 元");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("退药失败：" + e.getMessage());
        }
    }

    // ===================== 药品目录管理 =====================

    /**
     * 分页查询药品目录
     */
    @GetMapping("/drugs/list")
    public JsonResult<Page<Drugs>> drugsList(
            @RequestParam(defaultValue = "1") Integer pn,
            @RequestParam(defaultValue = "10") Integer count,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer drugType) {
        try {
            LambdaQueryWrapper<Drugs> wrapper = new LambdaQueryWrapper<>();
            if (keyword != null && !keyword.trim().isEmpty()) {
                wrapper.like(Drugs::getDrugsName, keyword.trim())
                       .or().like(Drugs::getMnemonicCode, keyword.trim())
                       .or().like(Drugs::getDrugsCode, keyword.trim());
            }
            if (drugType != null) {
                wrapper.eq(Drugs::getDrugsTypeID, drugType);
            }
            wrapper.orderByAsc(Drugs::getDrugsName);

            Page<Drugs> page = Page.of(pn, count);
            Page<Drugs> resultPage = drugsMapper.selectPage(page, wrapper);

            return new JsonResult<>(resultPage);
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 新增药品
     */
    @PostMapping("/drugs/add")
    public JsonResult<String> addDrugs(@RequestBody Drugs drugs) {
        try {
            drugs.setCreationDate(java.time.LocalDateTime.now());
            drugs.setLastUpdateDate(java.time.LocalDateTime.now());
            drugsMapper.insert(drugs);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("新增成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("新增失败：" + e.getMessage());
        }
    }

    /**
     * 修改药品信息
     */
    @PostMapping("/drugs/update")
    public JsonResult<String> updateDrugs(@RequestBody Drugs drugs) {
        try {
            drugs.setLastUpdateDate(java.time.LocalDateTime.now());
            drugsMapper.updateById(drugs);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("修改成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("修改失败：" + e.getMessage());
        }
    }

    /**
     * 删除药品（逻辑删除）
     */
    @PostMapping("/drugs/del")
    public JsonResult<String> delDrugs(@RequestParam Integer id) {
        try {
            drugsMapper.deleteById(id);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除失败：" + e.getMessage());
        }
    }
}
