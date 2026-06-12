package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.User;
import com.neuedu.hisweb.utils.UserUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 门诊医生-工作量统计
 */
@RestController
@RequestMapping("/neudoc/workload")
@CrossOrigin
public class WorkloadController {

    @Autowired
    private com.neuedu.hisweb.mapper.RegisterMapper registerMapper;

    @Autowired
    private com.neuedu.hisweb.mapper.PatientcostsMapper patientcostsMapper;

    @Autowired
    private com.neuedu.hisweb.mapper.DepartmentMapper departmentMapper;

    @GetMapping
    public JsonResult<List<Map<String, Object>>> getWorkload(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        try {
            Object loginUser = UserUtils.getLoginUser();
            Integer userId = null;
            String userName = "";
            Integer deptId = null;
            String deptName = "";
            if (loginUser != null) {
                User u = (User) loginUser;
                userId = u.getId();
                userName = u.getRealName();
                deptId = u.getDeptID();
                var dept = departmentMapper.selectById(deptId);
                if (dept != null) deptName = dept.getDeptName();
            }

            // 统计看诊数量
            int totalCount = 0;
            int completedCount = 0;
            int pendingCount = 0;
            int prescriptionCount = 0;
            int checkCount = 0;
            int inspectCount = 0;
            double amount = 0.0;

            if (userId != null) {
                com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.neuedu.hisweb.entity.Register> regWrapper =
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
                regWrapper.eq(com.neuedu.hisweb.entity.Register::getUserID, userId);
                if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                    regWrapper.ge(com.neuedu.hisweb.entity.Register::getVisitDate, startDate)
                              .le(com.neuedu.hisweb.entity.Register::getVisitDate, endDate);
                }
                List<com.neuedu.hisweb.entity.Register> regList = registerMapper.selectList(regWrapper);
                totalCount = regList.size();
                for (com.neuedu.hisweb.entity.Register r : regList) {
                    if (r.getVisitState() != null && r.getVisitState() == 2) {
                        completedCount++;
                    } else if (r.getVisitState() != null && r.getVisitState() == 1) {
                        pendingCount++;
                    }
                }

                // 统计费用相关数量
                if (!regList.isEmpty()) {
                    List<Integer> regIds = regList.stream().map(com.neuedu.hisweb.entity.Register::getId).toList();
                    com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.neuedu.hisweb.entity.Patientcosts> costWrapper =
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
                    costWrapper.in(com.neuedu.hisweb.entity.Patientcosts::getRegistID, regIds)
                               .isNull(com.neuedu.hisweb.entity.Patientcosts::getBackID);
                    List<com.neuedu.hisweb.entity.Patientcosts> costList = patientcostsMapper.selectList(costWrapper);
                    for (com.neuedu.hisweb.entity.Patientcosts pc : costList) {
                        if (pc.getItemType() != null && pc.getItemType() == 2) {
                            prescriptionCount++;
                        } else if (pc.getItemType() != null && pc.getItemType() == 1) {
                            // 非药品：通过name简单区分检查/检验（实际应用中应该有更准确的字段）
                            String name = pc.getName() != null ? pc.getName() : "";
                            if (name.contains("检验") || name.contains("化验") || name.contains("血") || name.contains("尿")) {
                                inspectCount++;
                            } else if (name.contains("检查") || name.contains("CT") || name.contains("X光") || name.contains("B超") || name.contains("核磁")) {
                                checkCount++;
                            } else {
                                checkCount++;
                            }
                        }
                        amount += pc.getPrice() * pc.getAmount();
                    }
                }
            }

            List<Map<String, Object>> list = new ArrayList<>();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("doctorName", userName);
            map.put("deptName", deptName);
            map.put("totalCount", totalCount);
            map.put("completedCount", completedCount);
            map.put("pendingCount", pendingCount);
            map.put("prescriptionCount", prescriptionCount);
            map.put("checkCount", checkCount);
            map.put("inspectCount", inspectCount);
            map.put("amount", amount);
            list.add(map);

            JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
            result.setResult(true);
            result.setData(list);
            return result;
        } catch (Exception e) {
            return new JsonResult<>("查询异常：" + e.getMessage());
        }
    }
}
