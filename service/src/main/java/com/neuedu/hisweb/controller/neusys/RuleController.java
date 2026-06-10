package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Rule;
import com.neuedu.hisweb.entity.vo.RuleVo;
import com.neuedu.hisweb.service.IRuleService;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// ... existing code ...

@RestController
@RequestMapping("/rule")
public class RuleController {

    @Autowired
    private IRuleService iService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getRulePage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                        @RequestParam(value = "count", defaultValue = "10") Integer count,
                                        @RequestParam(value = "keyword",required = false)String keyword,
                                        @RequestParam(value = "deptId",required = false)String deptId){
        Page<RuleVo> page=Page.of(pn,count);
        iService.selectPage(page,keyword,deptId);
        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<Rule> addRule(@RequestBody Rule rule){
        boolean rs= iService.save(rule);
        if(rs)return new JsonResult<Rule>(rule);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Rule> updateRule(@RequestBody Rule rule){
        boolean rs= iService.updateById(rule);
        if(rs)return new JsonResult<Rule>(rule);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Rule> delRule(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Rule> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除规则
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的规则");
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
            List<Rule> list;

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

            String[] headers = {"ID", "规则名称", "科室ID", "医生ID", "星期", "号源数量"};
            List<String[]> dataList = new ArrayList<>();

            for (Rule rule : list) {
                String[] row = {
                        rule.getId() != null ? rule.getId().toString() : "",
                        rule.getRuleName() != null ? rule.getRuleName() : "",
                        rule.getDeptID() != null ? rule.getDeptID().toString() : "",
                        rule.getUserID() != null ? rule.getUserID().toString() : "",
                        rule.getWeek() != null ? rule.getWeek() : "",
                        rule.getNum() != null ? rule.getNum().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "规则列表", headers, dataList);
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

                Rule rule = new Rule();
                rule.setRuleName(row[0]);
                if (row.length > 1 && !row[1].isEmpty()) {
                    rule.setDeptID(Integer.parseInt(row[1]));
                }
                if (row.length > 2 && !row[2].isEmpty()) {
                    rule.setUserID(Integer.parseInt(row[2]));
                }
                if (row.length > 3) {
                    rule.setWeek(row[3]);
                }
                if (row.length > 4 && !row[4].isEmpty()) {
                    rule.setNum(Integer.parseInt(row[4]));
                }
                rule.setDelMark(1);

                boolean saved = iService.save(rule);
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

