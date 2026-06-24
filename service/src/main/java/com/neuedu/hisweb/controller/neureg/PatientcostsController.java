package com.neuedu.hisweb.controller.neureg;

import com.neuedu.hisweb.entity.Checkapply;
import com.neuedu.hisweb.entity.Invoice;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.MedicalCard;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.entity.Register;
import com.neuedu.hisweb.mapper.CheckapplyMapper;
import com.neuedu.hisweb.mapper.InvoiceMapper;
import com.neuedu.hisweb.mapper.MedicalCardMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.utils.Utils;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author lynn
 * @since 2023-08-09
 */
@RestController
@RequestMapping("/patientcosts")
@CrossOrigin
public class PatientcostsController {

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private CheckapplyMapper checkapplyMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private MedicalCardMapper medicalCardMapper;

    @Autowired
    private InvoiceMapper invoiceMapper;

    /**
     * 根据病历号查询未收费的患者消费项目（药品/非药品）
     */
    @GetMapping("/unpaid")
    public JsonResult<Map<String, Object>> getUnpaidCosts(@RequestParam String caseNumber) {
        JsonResult<Map<String, Object>> result = new JsonResult<>();
        try {
            // 1. 根据病历号查询挂号记录
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Register> regWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            regWrapper.eq(Register::getCaseNumber, caseNumber)
                      .orderByDesc(Register::getId)
                      .last("limit 1");
            Register register = registerMapper.selectOne(regWrapper);

            if (register == null) {
                result.setResult(false);
                result.setErrMsg("未找到该病历号的挂号记录");
                return result;
            }

            // 2. 查询患者详细信息
            MedicalCard medicalCard = medicalCardMapper.selectById(register.getMedicalCardId());

            // 3. 查询未收费的消费项目（invoiceID为0表示未收费）
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Patientcosts> pcWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            pcWrapper.eq(Patientcosts::getRegistID, register.getId())
                     .eq(Patientcosts::getInvoiceID, 0)
                     .orderByDesc(Patientcosts::getCreatetime);
            List<Patientcosts> costsList = patientcostsMapper.selectList(pcWrapper);

            // 4. 组装患者信息
            Map<String, Object> patientInfo = new HashMap<>();
            patientInfo.put("caseNumber", caseNumber);
            patientInfo.put("realName", medicalCard != null ? medicalCard.getRealname() : "");
            patientInfo.put("idNumber", medicalCard != null ? medicalCard.getIdnumber() : "");
            patientInfo.put("addr", medicalCard != null ? medicalCard.getAddr() : "");
            patientInfo.put("registID", register.getId());

            // 5. 组装返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("patientInfo", patientInfo);
            data.put("costsList", costsList);

            result.setResult(true);
            result.setData(data);
            return result;
        } catch (Exception e) {
            result.setResult(false);
            result.setErrMsg("查询异常：" + e.getMessage());
            return result;
        }
    }

    /**
     * 收费结算
     * 请求体: { caseNumber, invoiceNum, feeType, realMoney, patientcostsIds[] }
     */
    @PostMapping("/charge")
    public JsonResult<String> charge(@RequestBody Map<String, Object> params) {
        JsonResult<String> result = new JsonResult<>();
        try {
            String caseNumber = (String) params.get("caseNumber");
            String invoiceNum = (String) params.get("invoiceNum");
            Integer feeType = params.get("feeType") != null ? Integer.parseInt(params.get("feeType").toString()) : 1;
            Double realMoney = params.get("realMoney") != null ? Double.parseDouble(params.get("realMoney").toString()) : 0;
            List<Integer> patientcostsIds = (List<Integer>) params.get("patientcostsIds");

            if (caseNumber == null || caseNumber.trim().isEmpty() || patientcostsIds == null || patientcostsIds.isEmpty()) {
                result.setResult(false);
                result.setErrMsg("参数不完整");
                return result;
            }

            // 1. 根据病历号查询挂号记录
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Register> regWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            regWrapper.eq(Register::getCaseNumber, caseNumber)
                      .orderByDesc(Register::getId)
                      .last("limit 1");
            Register register = registerMapper.selectOne(regWrapper);

            if (register == null) {
                result.setResult(false);
                result.setErrMsg("未找到该病历号的挂号记录");
                return result;
            }

            // 2. 查询选中的消费项目，计算应收金额
            double totalMoney = 0;
            for (Integer pcId : patientcostsIds) {
                Patientcosts pc = patientcostsMapper.selectById(pcId);
                if (pc != null && pc.getRegistID().equals(register.getId())) {
                    totalMoney += pc.getPrice() * pc.getAmount();
                }
            }

            // 3. 获取当前登录用户ID
            Integer userId = null;
            Object loginUser = UserUtils.getLoginUser();
            if (loginUser != null) {
                userId = ((com.neuedu.hisweb.entity.User) loginUser).getId();
            }

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            // 4. 创建发票
            Invoice invoice = new Invoice();
            invoice.setInvoiceNum(invoiceNum != null && !invoiceNum.trim().isEmpty() ? invoiceNum : Utils.getInvoiceNum());
            invoice.setMoney(totalMoney);
            invoice.setState(3); // 正常状态
            invoice.setCreationTime(dateStr);
            invoice.setRegistID(register.getId());
            invoice.setFeeType(feeType);
            invoice.setUserID(userId);
            invoiceMapper.insert(invoice);

            // 5. 更新消费记录
            for (Integer pcId : patientcostsIds) {
                Patientcosts pc = patientcostsMapper.selectById(pcId);
                if (pc != null && pc.getRegistID().equals(register.getId())) {
                    pc.setInvoiceID(invoice.getId());
                    pc.setPayTime(dateStr);
                    pc.setRegisterID(userId);
                    pc.setFeeType(feeType);
                    patientcostsMapper.updateById(pc);

                    // 同时更新 checkapply 状态为已缴费（state=2），用于医技工作站
                    com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Checkapply> caWrapper =
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
                    caWrapper.eq(Checkapply::getRegistID, register.getId())
                             .eq(Checkapply::getItemID, pc.getItemID())
                             .eq(Checkapply::getState, 1)
                             .orderByDesc(Checkapply::getCreationTime)
                             .last("limit 1");
                    Checkapply ca = checkapplyMapper.selectOne(caWrapper);
                    if (ca != null) {
                        ca.setState(2); // 2-已缴费/待执行
                        checkapplyMapper.updateById(ca);
                    }
                }
            }

            result.setResult(true);
            result.setData("收费成功，发票号：" + invoice.getInvoiceNum() + "，金额：" + String.format("%.2f", totalMoney) + "元");
            return result;
        } catch (Exception e) {
            result.setResult(false);
            result.setErrMsg("收费异常：" + e.getMessage());
            return result;
        }
    }
}

