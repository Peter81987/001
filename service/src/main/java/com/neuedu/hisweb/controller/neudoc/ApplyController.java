package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Checkrelation;
import com.neuedu.hisweb.entity.Checktemplate;
import com.neuedu.hisweb.entity.Patientcosts;
import com.neuedu.hisweb.entity.Checkapply;
import com.neuedu.hisweb.mapper.CheckapplyMapper;
import com.neuedu.hisweb.mapper.CheckrelationMapper;
import com.neuedu.hisweb.mapper.ChecktemplateMapper;
import com.neuedu.hisweb.mapper.PatientcostsMapper;
import com.neuedu.hisweb.mapper.RegisterMapper;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 门诊医生-检查/检验/处置申请管理
 */
@RestController
@RequestMapping("/neudoc/apply")
@CrossOrigin
public class ApplyController {

    @Autowired
    private PatientcostsMapper patientcostsMapper;

    @Autowired
    private RegisterMapper registerMapper;

    @Autowired
    private ChecktemplateMapper checktemplateMapper;

    @Autowired
    private CheckapplyMapper checkapplyMapper;

    @Autowired
    private CheckrelationMapper checkrelationMapper;

    /**
     * 获取某挂号记录下的申请列表
     */
    @GetMapping("/list")
    public JsonResult<List<Map<String, Object>>> getList(
            @RequestParam Integer registID,
            @RequestParam(defaultValue = "1") Integer applyType) {
        try {
            // 先查询该挂号记录下对应 applyType 的 checkapply，获取 itemID 集合
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Checkapply> caWrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            caWrapper.eq(Checkapply::getRegistID, registID)
                     .eq(Checkapply::getRecordType, applyType)
                     .orderByDesc(Checkapply::getCreationTime);
            List<Checkapply> caList = checkapplyMapper.selectList(caWrapper);
            Set<Integer> caItemIds = new HashSet<>();
            Map<Integer, Checkapply> caMap = new HashMap<>();
            for (Checkapply ca : caList) {
                caItemIds.add(ca.getItemID());
                // 用 itemID 作为 key（同一 registID + itemID 可能有多个，这里取最新的）
                if (!caMap.containsKey(ca.getItemID())) {
                    caMap.put(ca.getItemID(), ca);
                }
            }

            // 查询 patientcosts，按 itemID 限制为当前类型
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Patientcosts> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            wrapper.eq(Patientcosts::getRegistID, registID)
                   .eq(Patientcosts::getItemType, 1)
                   .ne(Patientcosts::getItemID, 1) // 排除挂号费记录
                   .isNull(Patientcosts::getBackID);
            if (!caItemIds.isEmpty()) {
                wrapper.in(Patientcosts::getItemID, caItemIds);
            } else {
                // 该类型下无 checkapply 记录，直接返回空列表
                JsonResult<List<Map<String, Object>>> emptyResult = new JsonResult<>();
                emptyResult.setResult(true);
                emptyResult.setData(new ArrayList<>());
                return emptyResult;
            }
            wrapper.orderByDesc(Patientcosts::getCreatetime);
            List<Patientcosts> list = patientcostsMapper.selectList(wrapper);

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Patientcosts pc : list) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", pc.getId());
                map.put("registID", pc.getRegistID());
                map.put("itemID", pc.getItemID());
                map.put("itemName", pc.getName());
                map.put("name", pc.getName());
                map.put("price", pc.getPrice());
                map.put("deptName", "");
                map.put("checkPart", "");
                map.put("urgent", false);
                map.put("status", pc.getInvoiceID() != null && pc.getInvoiceID() > 0 ? 2 : 1);
                map.put("result", "");
                map.put("createtime", pc.getCreatetime());

                // 合并 checkapply 信息，便于排查
                Checkapply ca = caMap.get(pc.getItemID());
                if (ca != null) {
                    map.put("checkapplyId", ca.getId());
                    map.put("checkapplyState", ca.getState());
                    map.put("checkapplyRecordType", ca.getRecordType());
                } else {
                    map.put("checkapplyId", null);
                    map.put("checkapplyState", null);
                    map.put("checkapplyRecordType", null);
                }

                resultList.add(map);
            }

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(resultList);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    /**
     * 保存申请项目（开立）
     * 请求体: { registID, applyType, items: [{itemID, name, price, amount, checkPart, purpose, urgent}, ...] }
     */
    @PostMapping("/save")
    public JsonResult<String> saveApply(@RequestBody Map<String, Object> params) {
        try {
            Integer registID = (Integer) params.get("registID");
            List<Map<String, Object>> items = (List<Map<String, Object>>) params.get("items");

            if (registID == null || items == null || items.isEmpty()) {
                return new JsonResult<>("参数不完整");
            }

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String dateStr = df.format(new Date());

            Integer userId = null;
            Object loginUser = UserUtils.getLoginUser();
            if (loginUser != null) {
                userId = ((com.neuedu.hisweb.entity.User) loginUser).getId();
            }

            Integer defaultDeptID = null;
            com.neuedu.hisweb.entity.Register reg = registerMapper.selectById(registID);
            if (reg != null) {
                defaultDeptID = reg.getDeptID();
            }

            int rs = 0;
            for (Map<String, Object> item : items) {
                Patientcosts pc = new Patientcosts();
                pc.setRegistID(registID);
                pc.setInvoiceID(0);
                Integer itemID = item.get("itemID") != null ? Integer.parseInt(item.get("itemID").toString()) : null;
                pc.setItemID(itemID);
                pc.setItemType(1); // 非药品
                String itemName = item.get("name") != null ? item.get("name").toString() : "";
                pc.setName(itemName);
                pc.setPrice(item.get("price") != null ? Double.parseDouble(item.get("price").toString()) : 0);
                pc.setAmount(item.get("amount") != null ? Double.parseDouble(item.get("amount").toString()) : 1);
                Integer deptID = item.get("deptID") != null ? Integer.parseInt(item.get("deptID").toString()) : null;
                pc.setDeptID(deptID != null ? deptID : defaultDeptID);
                pc.setCreatetime(dateStr);
                pc.setCreateOperID(userId);
                pc.setPayTime(dateStr);
                pc.setRegisterID(0);
                pc.setFeeType(reg != null ? reg.getSettleID() : 1);
                rs += patientcostsMapper.insert(pc);

                // 同时插入 checkapply 表，用于医技工作站流程跟踪
                Checkapply ca = new Checkapply();
                ca.setMedicalID(reg != null ? reg.getId() : registID);
                ca.setRegistID(registID);
                ca.setItemID(itemID);
                ca.setName(itemName);
                ca.setObjective(item.get("purpose") != null ? item.get("purpose").toString() : null);
                ca.setPosition(item.get("checkPart") != null ? item.get("checkPart").toString() : null);
                Object urgentObj = item.get("urgent");
                ca.setIsUrgent(urgentObj != null && (Boolean.parseBoolean(urgentObj.toString()) || "1".equals(urgentObj.toString())) ? 1 : 0);
                ca.setNum(item.get("amount") != null ? Integer.parseInt(item.get("amount").toString()) : 1);
                ca.setCreationTime(dateStr);
                ca.setDoctorID(userId);
                ca.setCheckOperID(0);
                ca.setResultOperID(0);
                ca.setState(1); // 1-已开立/待缴费
                // 从请求参数中获取 applyType，若未传则默认1（检查）
                Object applyTypeObj = params.get("applyType");
                Integer recordType = applyTypeObj != null ? Integer.parseInt(applyTypeObj.toString()) : 1;
                ca.setRecordType(recordType);
                checkapplyMapper.insert(ca);
            }

            if (rs > 0) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(true);
                result.setData("申请开立成功，共 " + rs + " 条记录");
                return result;
            } else {
                return new JsonResult<>("开立失败");
            }
        } catch (Exception e) {
            return new JsonResult<>("开立异常：" + e.getMessage());
        }
    }

    /**
     * 删除未收费的申请项目
     */
    @PostMapping("/del")
    public JsonResult<String> delApply(@RequestParam Integer id) {
        try {
            Patientcosts pc = patientcostsMapper.selectById(id);
            if (pc == null) {
                return new JsonResult<>("记录不存在");
            }
            // 只允许删除未收费的项目（invoiceID为0或null）
            if (pc.getInvoiceID() != null && pc.getInvoiceID() > 0) {
                return new JsonResult<>("已收费项目不能删除，请作废");
            }
            patientcostsMapper.deleteById(id);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除异常：" + e.getMessage());
        }
    }

    /**
     * 作废申请项目
     */
    @PostMapping("/void")
    public JsonResult<String> voidApply(@RequestParam Integer id) {
        try {
            Patientcosts pc = patientcostsMapper.selectById(id);
            if (pc == null) {
                return new JsonResult<>("记录不存在");
            }
            // 逻辑删除：设置backID标记
            pc.setBackID(-1);
            patientcostsMapper.updateById(pc);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("已作废");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("作废异常：" + e.getMessage());
        }
    }

    /**
     * 获取检查/检验结果（已录入结果的记录）
     */
    @GetMapping("/results")
    public JsonResult<List<Map<String, Object>>> getResults(@RequestParam Integer registID) {
        try {
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Checkapply> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            wrapper.eq(Checkapply::getRegistID, registID)
                   .eq(Checkapply::getState, 4) // 4-已完成（已录入结果）
                   .isNotNull(Checkapply::getResult)
                   .orderByDesc(Checkapply::getResultTime);
            List<Checkapply> list = checkapplyMapper.selectList(wrapper);

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Checkapply ca : list) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", ca.getId());
                map.put("name", ca.getName());
                map.put("result", ca.getResult());
                map.put("resultTime", ca.getResultTime());
                map.put("checkTime", ca.getCheckTime());
                map.put("recordType", ca.getRecordType());
                resultList.add(map);
            }

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(resultList);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询结果失败：" + e.getMessage());
        }
    }

    // ========== 医技模板管理 ==========

    @GetMapping("/template/list")
    public JsonResult<List<Map<String, Object>>> getTemplateList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) String type) {
        try {
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Checktemplate> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            wrapper.eq("DelMark", 1);
            if (keyword != null && !keyword.isEmpty()) {
                wrapper.like("Name", keyword);
            }
            if (scope != null && !scope.isEmpty()) {
                wrapper.eq("Scope", scope);
            }
            if (type != null && !type.isEmpty()) {
                wrapper.eq("RecordType", type);
            }
            List<Checktemplate> list = checktemplateMapper.selectList(wrapper);
            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Checktemplate ct : list) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("ID", ct.getId());
                map.put("Name", ct.getName());
                map.put("Scope", ct.getScope());
                map.put("ScopeName", "1".equals(ct.getScope()) ? "个人" : ("2".equals(ct.getScope()) ? "科室" : "全院"));
                map.put("RecordType", ct.getRecordType());
                map.put("TypeName", ct.getRecordType() != null ?
                        (ct.getRecordType() == 1 ? "检查" : (ct.getRecordType() == 2 ? "检验" : "处置")) : "");
                map.put("CreateTime", ct.getCreationTime());
                resultList.add(map);
            }
            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(resultList);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    @GetMapping("/template/detail")
    public JsonResult<List<Map<String, Object>>> getTemplateDetail(@RequestParam Integer templateID) {
        try {
            List<Map<String, Object>> list = checkrelationMapper.selectDetailsByTemplateId(templateID);
            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(list);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询失败：" + e.getMessage());
        }
    }

    @PostMapping("/template/save")
    public JsonResult<String> saveTemplate(@RequestBody Map<String, Object> params) {
        try {
            String name = (String) params.get("Name");
            Object scopeObj = params.get("Scope");
            Object recordTypeObj = params.get("RecordType");
            if (name == null || name.isEmpty()) {
                return new JsonResult<>("模板名称不能为空");
            }
            Checktemplate ct = new Checktemplate();
            ct.setName(name);
            ct.setScope(scopeObj != null ? scopeObj.toString() : "1");
            ct.setRecordType(recordTypeObj != null ? Integer.parseInt(recordTypeObj.toString()) : 1);
            ct.setUserID(1); // 默认医生ID，实际应从登录用户获取
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            ct.setCreationTime(df.format(new Date()));
            ct.setDelMark(1);
            checktemplateMapper.insert(ct);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("保存成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("保存失败：" + e.getMessage());
        }
    }

    @PostMapping("/template/update")
    public JsonResult<String> updateTemplate(@RequestBody Map<String, Object> params) {
        try {
            Object idObj = params.get("ID");
            if (idObj == null) {
                return new JsonResult<>("ID不能为空");
            }
            Checktemplate ct = checktemplateMapper.selectById(Integer.parseInt(idObj.toString()));
            if (ct == null) {
                return new JsonResult<>("模板不存在");
            }
            String name = (String) params.get("Name");
            Object scopeObj = params.get("Scope");
            Object recordTypeObj = params.get("RecordType");
            if (name != null) ct.setName(name);
            if (scopeObj != null) ct.setScope(scopeObj.toString());
            if (recordTypeObj != null) ct.setRecordType(Integer.parseInt(recordTypeObj.toString()));
            checktemplateMapper.updateById(ct);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("修改成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("修改失败：" + e.getMessage());
        }
    }

    @PostMapping("/template/del")
    public JsonResult<String> delTemplate(@RequestParam Integer id) {
        try {
            checktemplateMapper.deleteById(id);
            // 级联删除模板明细
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Checkrelation> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            wrapper.eq("CheckTempID", id);
            checkrelationMapper.delete(wrapper);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除失败：" + e.getMessage());
        }
    }

    @PostMapping("/template/item/add")
    public JsonResult<String> addTemplateItem(@RequestBody Map<String, Object> params) {
        try {
            Object templateIDObj = params.get("templateID");
            Object itemIDObj = params.get("itemID");
            String checkPart = (String) params.get("checkPart");
            if (templateIDObj == null || itemIDObj == null) {
                return new JsonResult<>("参数不完整");
            }
            Checkrelation cr = new Checkrelation();
            cr.setCheckTempID(Integer.parseInt(templateIDObj.toString()));
            cr.setCheckProjID(Integer.parseInt(itemIDObj.toString()));
            cr.setPosition(checkPart);
            checkrelationMapper.insert(cr);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("添加成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("添加失败：" + e.getMessage());
        }
    }

    @PostMapping("/template/item/del")
    public JsonResult<String> delTemplateItem(@RequestParam Integer id) {
        try {
            checkrelationMapper.deleteById(id);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除失败：" + e.getMessage());
        }
    }
}
