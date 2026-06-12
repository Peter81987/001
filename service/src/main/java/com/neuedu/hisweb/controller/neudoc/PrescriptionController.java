package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.Invoice;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.mapper.InvoiceMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.utils.Utils;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 门诊医生-处方管理
 */
@RestController
@RequestMapping("/neudoc/prescription")
@CrossOrigin
public class PrescriptionController {

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private InvoiceMapper invoiceMapper;

    @Autowired
    private RegisterMapper registerMapper;

    /**
     * 获取某挂号记录下所有药品费用记录（处方明细）
     */
    @GetMapping("/list")
    public JsonResult<List<Patientcosts>> getList(@RequestParam Integer registID,
                                                   @RequestParam(defaultValue = "2") Integer itemType,
                                                   @RequestParam(required = false) Integer drugType) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Patientcosts> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(Patientcosts::getRegistID, registID)
               .eq(Patientcosts::getItemType, itemType)
               .isNull(Patientcosts::getBackID)
               .orderByDesc(Patientcosts::getCreatetime);
        List<Patientcosts> list = patientcostsMapper.selectList(wrapper);
        JsonResult<List<Patientcosts>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 开立处方：批量保存药品到Patientcosts，invoiceID留空（待挂号员收费时再关联）
     * 请求体: { registID, items: [{itemID, name, price, amount, deptID}, ...] }
     */
    @PostMapping("/save")
    public JsonResult<String> savePrescription(@RequestBody Map<String, Object> params) {
        try {
            Integer registID = (Integer) params.get("registID");
            List<Map<String, Object>> items = (List<Map<String, Object>>) params.get("items");

            if (registID == null || items == null || items.isEmpty()) {
                return new JsonResult<>("参数不完整");
            }

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            // 获取当前登录用户ID
            Integer userId = null;
            Object loginUser = UserUtils.getLoginUser();
            if (loginUser != null) {
                userId = ((com.neuedu.hisweb.entity.User) loginUser).getId();
            }

            // 查询挂号记录获取科室ID作为药品的默认执行科室
            Integer defaultDeptID = null;
            com.neuedu.hisweb.entity.Register reg = registerMapper.selectById(registID);
            if (reg != null) {
                defaultDeptID = reg.getDeptID();
            }

            // 保存每个药品到Patientcosts，invoiceID 为 null 表示未收费
            int rs = 0;
            for (Map<String, Object> item : items) {
                Patientcosts pc = new Patientcosts();
                pc.setRegistID(registID);
                // invoiceID = 0 表示未收费，挂号员收费后更新为真实发票ID
                pc.setInvoiceID(0);
                pc.setItemID(item.get("itemID") != null ? Integer.parseInt(item.get("itemID").toString()) : null);
                pc.setItemType(2); // 药品
                pc.setName(item.get("name") != null ? item.get("name").toString() : "");
                pc.setPrice(item.get("price") != null ? Double.parseDouble(item.get("price").toString()) : 0);
                pc.setAmount(item.get("amount") != null ? Double.parseDouble(item.get("amount").toString()) : 1);
                Integer deptID = item.get("deptID") != null ? Integer.parseInt(item.get("deptID").toString()) : null;
                pc.setDeptID(deptID != null ? deptID : defaultDeptID);
                pc.setCreatetime(dateStr);
                pc.setCreateOperID(userId);
                // 初始状态为未收费，给 NOT NULL 字段赋默认值，收费时由 cashier 更新
                pc.setPayTime(dateStr);
                pc.setRegisterID(0);
                pc.setFeeType(reg != null ? reg.getSettleID() : 1);
                rs += patientcostsMapper.insert(pc);
            }

            if (rs > 0) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(true);
                result.setData("处方开立成功，共 " + rs + " 条药品记录，等待挂号员收费");
                return result;
            } else {
                return new JsonResult<>("处方开立失败");
            }
        } catch (Exception e) {
            return new JsonResult<>("处方开立异常：" + e.getMessage());
        }
    }

    /**
     * 作废处方（根据发票ID作废）
     */
    @PostMapping("/void")
    public JsonResult<String> voidPrescription(@RequestParam Integer invoiceID) {
        try {
            Invoice invoice = invoiceMapper.selectById(invoiceID);
            if (invoice == null) {
                return new JsonResult<>("发票不存在");
            }
            if (invoice.getState() == 7) {
                return new JsonResult<>("该处方已作废");
            }

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            // 获取当前登录用户ID
            Integer userId = null;
            Object loginUser2 = UserUtils.getLoginUser();
            if (loginUser2 != null) {
                userId = ((com.neuedu.hisweb.entity.User) loginUser2).getId();
            }

            // 创建冲红发票
            Invoice voidInvoice = new Invoice();
            voidInvoice.setInvoiceNum(invoice.getInvoiceNum());
            voidInvoice.setMoney(invoice.getMoney());
            voidInvoice.setState(7); // 冲红
            voidInvoice.setCreationTime(dateStr);
            voidInvoice.setRegistID(invoice.getRegistID());
            voidInvoice.setFeeType(invoice.getFeeType());
            voidInvoice.setBack(String.valueOf(invoice.getId()));
            voidInvoice.setUserID(userId);
            invoiceMapper.insert(voidInvoice);

            // 作废原发票
            invoice.setState(7);
            invoiceMapper.updateById(invoice);

            // 更新Patientcosts中的记录标记退费
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Patientcosts> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            wrapper.eq(Patientcosts::getInvoiceID, invoiceID);
            List<Patientcosts> costsList = patientcostsMapper.selectList(wrapper);
            for (Patientcosts pc : costsList) {
                // 创建退费记录
                Patientcosts voidPc = new Patientcosts();
                voidPc.setRegistID(pc.getRegistID());
                voidPc.setInvoiceID(voidInvoice.getId());
                voidPc.setItemID(pc.getItemID());
                voidPc.setItemType(pc.getItemType());
                voidPc.setName(pc.getName());
                voidPc.setPrice(pc.getPrice());
                voidPc.setAmount(-pc.getAmount()); // 退费数量为负
                voidPc.setDeptID(pc.getDeptID());
                voidPc.setCreatetime(dateStr);
                voidPc.setCreateOperID(pc.getCreateOperID());
                voidPc.setPayTime(dateStr);
                voidPc.setRegisterID(pc.getRegisterID());
                voidPc.setFeeType(pc.getFeeType());
                voidPc.setBackID(pc.getId());
                patientcostsMapper.insert(voidPc);
            }

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("处方已作废");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("作废异常：" + e.getMessage());
        }
    }

    /**
     * 医生端费用查询：查询某挂号记录下所有费用（含已收费/未收费）
     */
    @GetMapping("/costquery")
    public JsonResult<List<Patientcosts>> costQuery(@RequestParam Integer registID) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Patientcosts> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(Patientcosts::getRegistID, registID)
               .isNull(Patientcosts::getBackID)
               .orderByDesc(Patientcosts::getCreatetime);
        List<Patientcosts> list = patientcostsMapper.selectList(wrapper);
        JsonResult<List<Patientcosts>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }
}
