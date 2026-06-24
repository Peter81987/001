package com.neuedu.hisweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantType;
import com.neuedu.hisweb.entity.Invoice;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.entity.Register;
import com.neuedu.hisweb.entity.vo.RegParam;
import com.neuedu.hisweb.entity.vo.RegisterVo;
import com.neuedu.hisweb.mapper.InvoiceMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.mapper.SchedulingMapper;
import com.neuedu.hisweb.service.IRegisterService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.neuedu.hisweb.service.ISchedulingService;
import com.neuedu.hisweb.utils.Utils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author lynn
 * @since 2023-08-09
 */
@Service
@Transactional
public class RegisterServiceImpl extends ServiceImpl<RegisterMapper, Register> implements IRegisterService {
    @Autowired
    private InvoiceMapper invoiceMapper;
    @Autowired
    private PatientcostsMapper patientcostsMapper;
    @Autowired
    private SchedulingMapper schedulingMapper;

    /**
     * *挂号
     * @param param
     * @return
     */
    public boolean saveRegister(RegParam param) {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
        String date_str=df.format(new Date()).toString();
        Register register=param.getRegister();
        register.setRegistTime(date_str);
        register.setVisitDate(date_str);//挂号时间
        register.setVisitState(1);//本次看诊状态

        // 根据就诊卡查询历史病历号，有则复用，无则生成新的（方便后续关联病历本）
        String historyCaseNumber = getBaseMapper().getCaseNumberByMedicalCardId(register.getMedicalCardId());
        if (historyCaseNumber != null && !historyCaseNumber.isEmpty()) {
            register.setCaseNumber(historyCaseNumber);
        } else {
            register.setCaseNumber(String.valueOf(getBaseMapper().getMaxCaseNumber() + 1));
        }

        int rs=getBaseMapper().insert(register);

        // 挂号费暂不创建发票，invoiceID=0 表示未收费，由挂号员在收费页面统一收费
        Patientcosts patientcosts=new Patientcosts();
        patientcosts.setRegistID(register.getId());
        patientcosts.setInvoiceID(0);
        patientcosts.setName("挂号费");
        double registFee = (param.getScheduling() != null) ? param.getScheduling().getRegistFee() : 0;
        patientcosts.setPrice(registFee);
        patientcosts.setDeptID(register.getDeptID());
        patientcosts.setItemID(1);
        patientcosts.setItemType(1);
        patientcosts.setAmount(1);
        patientcosts.setCreatetime(register.getRegistTime());
        patientcosts.setCreateOperID(register.getRegisterID());
        // 初始状态为未收费，给 NOT NULL 字段赋默认值，收费时由 cashier 更新
        patientcosts.setPayTime(date_str);
        patientcosts.setRegisterID(0);
        patientcosts.setFeeType(register.getSettleID());
        rs+=patientcostsMapper.insert(patientcosts);

        // 如果需要病历本，额外加收1元病历本费
        if ("是".equals(register.getIsBook())) {
            Patientcosts bookCost = new Patientcosts();
            bookCost.setRegistID(register.getId());
            bookCost.setInvoiceID(0);
            bookCost.setName("病历本");
            bookCost.setPrice(1.0);
            bookCost.setDeptID(register.getDeptID());
            bookCost.setItemID(1);
            bookCost.setItemType(1);
            bookCost.setAmount(1);
            bookCost.setCreatetime(register.getRegistTime());
            bookCost.setCreateOperID(register.getRegisterID());
            bookCost.setPayTime(date_str);
            bookCost.setRegisterID(0);
            bookCost.setFeeType(register.getSettleID());
            rs += patientcostsMapper.insert(bookCost);
        }

        // 仅当有排班ID时才更新排班已用号额
        if (param.getScheduling() != null && param.getScheduling().getId() != null) {
            rs+=schedulingMapper.updateByRegister(param.getScheduling().getId());
        }

        return rs>=2;
    }

    @Override
    public String getCaseNumberByMedicalCardId(Integer medicalCardId) {
        String historyCaseNumber = getBaseMapper().getCaseNumberByMedicalCardId(medicalCardId);
        if (historyCaseNumber != null && !historyCaseNumber.isEmpty()) {
            return historyCaseNumber;
        } else {
            return String.valueOf(getBaseMapper().getMaxCaseNumber() + 1);
        }
    }

    /**
     * *分页查询
     * @param page
     * @param deptId
     * @param keyword
     * @param regDate
     * @return
     */
    @Override
    public Page<RegisterVo> selectPage(Page<RegisterVo> page,Integer deptId,Integer docId,Integer state,String keyword,String regDate) {
        return getBaseMapper().selectPage(page,deptId,docId,state,keyword,regDate);
    }

    /**
     * *退号
     * @param
     * @return
     */
    @Override
    public boolean updateRegisterState(RegParam param) {

        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");//设置日期格式
        String date_str=df.format(new Date()).toString();

        RegisterVo register=param.getRegisterVo();

        // 校验挂号记录状态
        Register currentRegister = getBaseMapper().selectById(register.getId());
        if (currentRegister == null) {
            throw new RuntimeException("挂号记录不存在");
        }
        if (currentRegister.getVisitState() == 2) {
            throw new RuntimeException("已看诊，不能退号");
        }
        if (currentRegister.getVisitState() == 4) {
            throw new RuntimeException("已退号，不能二次退号");
        }

        //退发票：兼容挂号费已收费（有发票）和未收费（invoiceID=0）两种情况
        LambdaQueryWrapper<Invoice> queryWrapper=new LambdaQueryWrapper<>();
        queryWrapper.eq(Invoice::getRegistID,register.getId())
                .eq(Invoice::getState,3);
        Invoice oldInvoice=invoiceMapper.selectOne(queryWrapper);

        int rs = 0;
        if (oldInvoice != null) {
            Invoice invoice=new Invoice();
            invoice.setMoney(oldInvoice.getMoney());
            invoice.setState(7);//发票冲红状态==7
            invoice.setCreationTime(date_str);
            invoice.setUserID(param.getUserVo().getId());
            invoice.setRegistID(register.getId());
            invoice.setInvoiceNum(oldInvoice.getInvoiceNum());
            invoice.setFeeType(register.getSettleID());
            invoice.setBack(String.valueOf(oldInvoice.getId()));
            rs += invoiceMapper.insert(invoice);

            //新增操作记录
            LambdaQueryWrapper<Patientcosts> lambdaQueryWrapper=new LambdaQueryWrapper<>();
            lambdaQueryWrapper.eq(Patientcosts::getRegistID,register.getId())
                    .eq(Patientcosts::getInvoiceID,oldInvoice.getId());
            Patientcosts oldPatie=patientcostsMapper.selectOne(lambdaQueryWrapper);
            if (oldPatie != null) {
                Patientcosts patientcosts=new Patientcosts();
                patientcosts.setRegistID(register.getId());
                patientcosts.setInvoiceID(invoice.getId());
                patientcosts.setItemID(1);
                patientcosts.setItemType(1);
                patientcosts.setName("挂号费");
                patientcosts.setPrice(invoice.getMoney());
                patientcosts.setAmount(-1);
                patientcosts.setDeptID(register.getDeptID());
                patientcosts.setCreatetime(date_str);
                patientcosts.setCreateOperID(register.getRegisterID());
                patientcosts.setRegisterID(param.getUserVo().getId());
                patientcosts.setPayTime(date_str);
                patientcosts.setFeeType(register.getSettleID());
                patientcosts.setBackID(oldPatie.getId());
                rs += patientcostsMapper.insert(patientcosts);
            }
        }

        //修改挂号记录
        rs += getBaseMapper().updateVisitState(register.getId(),4);
        rs += schedulingMapper.updateByBackRegister(register.getVisitDate(),register.getNoon(),register.getUserID());

        return rs >= 2;
    }

    /**
     * 诊毕：更新挂号记录状态为已看诊(visitState=2)
     */
    @Override
    public boolean completeVisit(Integer registID) {
        Register currentRegister = getBaseMapper().selectById(registID);
        if (currentRegister == null) {
            throw new RuntimeException("挂号记录不存在");
        }
        if (currentRegister.getVisitState() == 2) {
            throw new RuntimeException("该患者已完成看诊");
        }
        if (currentRegister.getVisitState() == 4) {
            throw new RuntimeException("该患者已退号");
        }
        int rs = getBaseMapper().updateVisitState(registID, 2);
        return rs > 0;
    }


}
