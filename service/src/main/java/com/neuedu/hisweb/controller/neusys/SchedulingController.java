package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Scheduling;

import com.neuedu.hisweb.entity.vo.SchedulingVo;
import com.neuedu.hisweb.service.ISchedulingService;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

// ... existing code ...

@RestController
@RequestMapping("/scheduling")
public class SchedulingController {
    @Autowired
    private ISchedulingService iService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getSchedulingPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                              @RequestParam(value = "count", defaultValue = "10") Integer count,
                                              @RequestParam(value = "keyword",required = false)String keyword,
                                              @RequestParam(value = "deptId",required = false)String deptId,
                                              @RequestParam(value = "userId",required = false)String userId,
                                              @RequestParam(value = "regLevel",required = false)String  regLevel,
                                              @RequestParam(value = "noon",required = false)String  noon,
                                              @RequestParam(value = "start",required = false)String start,
                                              @RequestParam(value = "end",required = false)String end){
        Page<SchedulingVo> page=Page.of(pn,count);
        iService.selectPage(page,keyword,deptId,userId,regLevel,noon,start,end);
        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<Scheduling> addScheduling(@RequestBody Collection<Scheduling> schedulings){
        try {
            boolean rs= iService.saveBatch(schedulings);
            if(rs)return new JsonResult<Scheduling>(true);
            else return new JsonResult<>("修改失败");
        }catch (Exception ex){
            return  new JsonResult<>("排班计划已存在");
        }

    }

    @PostMapping("/update")
    public JsonResult<Scheduling> updateScheduling(@RequestBody Scheduling scheduling){
        boolean rs= iService.updateById(scheduling);
        if(rs)return new JsonResult<Scheduling>(scheduling);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Scheduling> delScheduling(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Scheduling> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除排班
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的排班");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iService.removeByIds(ids);
        System.out.println("删除结果: " + success);
        if (success) {
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            return result;
        } else {
            return new JsonResult<>("批量删除失败");
        }
    }

    /**
     * 导出Excel
     */
    // ... existing code ...

    /**
     * 导出Excel
     */
    // ... existing code ...

    /**
     * 导出Excel
     */
    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(value = "ids", required = false) String ids) {
        try {
            List<Scheduling> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iService.listByIds(idList);
            } else {
                list = iService.list();
            }

            String[] headers = {"ID", "排班日期", "科室ID", "医生ID", "午别", "规则ID", "已预约人数"};
            List<String[]> dataList = new ArrayList<>();

            for (Scheduling scheduling : list) {
                String[] row = {
                        scheduling.getId() != null ? scheduling.getId().toString() : "",
                        scheduling.getSchedDate() != null ? scheduling.getSchedDate() : "",
                        scheduling.getDeptID() != null ? scheduling.getDeptID().toString() : "",
                        scheduling.getUserID() != null ? scheduling.getUserID().toString() : "",
                        scheduling.getNoon() != null ? scheduling.getNoon() : "",
                        scheduling.getRuleID() != null ? scheduling.getRuleID().toString() : "",
                        scheduling.getRegNum() != null ? scheduling.getRegNum().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "排班列表", headers, dataList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

// ... existing code ...


    /**
     * 导入Excel
     */
    @PostMapping("/import")
    public JsonResult<String> importExcel(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(false);
                result.setErrMsg("文件不能为空");
                return result;
            }

            List<String[]> dataList = ExcelUtils.importExcel(file, 1);
            if (dataList.isEmpty()) {
                JsonResult<String> result = new JsonResult<>();
                result.setResult(false);
                result.setErrMsg("Excel文件中没有数据");
                return result;
            }

            int successCount = 0;

            for (String[] row : dataList) {
                if (row.length < 2) continue;

                Scheduling scheduling = new Scheduling();
                scheduling.setSchedDate(row[0]);
                if (row.length > 1 && !row[1].isEmpty()) {
                    scheduling.setDeptID(Integer.parseInt(row[1]));
                }
                if (row.length > 2 && !row[2].isEmpty()) {
                    scheduling.setUserID(Integer.parseInt(row[2]));
                }
                if (row.length > 3) {
                    scheduling.setNoon(row[3]);
                }
                if (row.length > 4 && !row[4].isEmpty()) {
                    scheduling.setRuleID(Integer.parseInt(row[4]));
                }
                if (row.length > 5 && !row[5].isEmpty()) {
                    scheduling.setRegNum(Integer.parseInt(row[5]));
                } else {
                    scheduling.setRegNum(0);
                }
                scheduling.setDelMark(1);

                boolean saved = iService.save(scheduling);
                if (saved) {
                    successCount++;
                }
            }

            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("成功导入" + successCount + "条数据");
            return result;
        } catch (IOException e) {
            e.printStackTrace();
            JsonResult<String> result = new JsonResult<>();
            result.setResult(false);
            result.setErrMsg("导入失败：" + e.getMessage());
            return result;
        }
    }

}

