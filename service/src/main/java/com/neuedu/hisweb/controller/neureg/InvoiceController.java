package com.neuedu.hisweb.controller.neureg;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Invoice;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalCard;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.entity.Register;
import com.neuedu.hisweb.mapper.InvoiceMapper;
import com.neuedu.hisweb.mapper.MedicalCardMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * <p>
 *  前端控制器
 * </p>
 * 发票
 * @author lynn
 * @since 2023-08-09
 */
@RestController
@RequestMapping("/invoice")
@CrossOrigin
public class InvoiceController {

    @Autowired
    private InvoiceMapper invoiceMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    /**
     * 查询发票列表（支持按病历号、发票号模糊查询）
     */
    @GetMapping("/list")
    public JsonResult<Page<Map<String, Object>>> list(
            @RequestParam(value = "pn", defaultValue = "1") Integer pn,
            @RequestParam(value = "count", defaultValue = "10") Integer count,
            @RequestParam(value = "keyword", required = false) String keyword) {

        try {
            // 1. 先查发票表
            LambdaQueryWrapper<Invoice> wrapper = new LambdaQueryWrapper<>();
            if (keyword != null && !keyword.trim().isEmpty()) {
                String kw = keyword.trim();
                // 按发票号模糊匹配
                wrapper.like(Invoice::getInvoiceNum, kw);
            }
            wrapper.orderByDesc(Invoice::getCreationTime);

            Page<Invoice> page = Page.of(pn, count);
            Page<Invoice> resultPage = invoiceMapper.selectPage(page, wrapper);

            // 如果需要按病历号过滤，因为病历号在 Register 表中，需要二次过滤
            List<Invoice> invoices = resultPage.getRecords();
            if (keyword != null && !keyword.trim().isEmpty()) {
                String kw = keyword.trim();
                // 尝试按病历号匹配：先查 register 获取 registID
                LambdaQueryWrapper<Register> regWrapper = new LambdaQueryWrapper<>();
                regWrapper.eq(Register::getCaseNumber, kw);
                List<Register> regList = registerMapper.selectList(regWrapper);
                Set<Integer> matchedRegistIds = new HashSet<>();
                for (Register r : regList) {
                    matchedRegistIds.add(r.getId());
                }

                // 过滤 invoice 列表
                List<Invoice> filtered = new ArrayList<>();
                for (Invoice inv : invoices) {
                    if (inv.getInvoiceNum() != null && inv.getInvoiceNum().contains(kw)) {
                        filtered.add(inv);
                    } else if (matchedRegistIds.contains(inv.getRegistID())) {
                        filtered.add(inv);
                    }
                }
                invoices = filtered;
            }

            // 2. 关联 Register 和 MedicalCard 获取患者信息
            Set<Integer> registIdSet = new HashSet<>();
            for (Invoice inv : invoices) {
                if (inv.getRegistID() != null) {
                    registIdSet.add(inv.getRegistID());
                }
            }

            Map<Integer, Register> registerMap = new HashMap<>();
            Map<Integer, MedicalCard> medicalCardMap = new HashMap<>();

            if (!registIdSet.isEmpty()) {
                List<Register> registers = registerMapper.selectBatchIds(new ArrayList<>(registIdSet));
                for (Register r : registers) {
                    registerMap.put(r.getId(), r);
                }

                Set<Integer> medicalCardIdSet = new HashSet<>();
                for (Register r : registers) {
                    if (r.getMedicalCardId() != null) {
                        medicalCardIdSet.add(r.getMedicalCardId());
                    }
                }

                if (!medicalCardIdSet.isEmpty()) {
                    List<MedicalCard> medicalCards = medicalCardMapper.selectBatchIds(new ArrayList<>(medicalCardIdSet));
                    for (MedicalCard mc : medicalCards) {
                        medicalCardMap.put(mc.getId(), mc);
                    }
                }
            }

            // 3. 组装返回数据
            List<Map<String, Object>> records = new ArrayList<>();
            for (Invoice inv : invoices) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", inv.getId());
                map.put("invoiceNum", inv.getInvoiceNum());
                map.put("money", inv.getMoney());
                map.put("state", inv.getState());
                map.put("creationTime", inv.getCreationTime());
                map.put("feeType", inv.getFeeType());
                map.put("registID", inv.getRegistID());

                Register reg = registerMap.get(inv.getRegistID());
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
            e.printStackTrace();
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 查询发票详情（包含 patientcosts 明细）
     */
    @GetMapping("/detail")
    public JsonResult<Map<String, Object>> detail(@RequestParam Integer id) {
        try {
            Invoice invoice = invoiceMapper.selectById(id);
            if (invoice == null) {
                return new JsonResult<>("发票不存在");
            }

            // 查询患者信息
            Register reg = registerMapper.selectById(invoice.getRegistID());
            MedicalCard mc = null;
            if (reg != null && reg.getMedicalCardId() != null) {
                mc = medicalCardMapper.selectById(reg.getMedicalCardId());
            }

            // 查询消费明细
            LambdaQueryWrapper<Patientcosts> pcWrapper = new LambdaQueryWrapper<>();
            pcWrapper.eq(Patientcosts::getInvoiceID, invoice.getId())
                     .isNull(Patientcosts::getBackID)
                     .orderByDesc(Patientcosts::getCreatetime);
            List<Patientcosts> costsList = patientcostsMapper.selectList(pcWrapper);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("invoice", invoice);
            data.put("caseNumber", reg != null ? reg.getCaseNumber() : "");
            data.put("realName", mc != null ? mc.getRealname() : "");
            data.put("costsList", costsList);

            JsonResult<Map<String, Object>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(data);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }
}

