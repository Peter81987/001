package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantType;
import com.neuedu.hisweb.entity.Disease;
import com.neuedu.hisweb.entity.Expenseclass;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.vo.DiseaseVo;
import com.neuedu.hisweb.service.IDiseaseService;
import com.neuedu.hisweb.service.IExpenseclassService;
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
@RequestMapping("/expenseclass")
public class ExpenseclassController {
    @Autowired
    private IExpenseclassService iService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getExpenseClassPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                                @RequestParam(value = "count", defaultValue = "10") Integer count,
                                                @RequestParam(value = "keyword",required = false)String keyword){
        Page<Expenseclass> page=Page.of(pn,count);
        if(keyword!=null){
            LambdaQueryWrapper<Expenseclass> queryWrapper=new LambdaQueryWrapper<>();
            queryWrapper.like(Expenseclass::getExpCode,keyword)
                    .or().like(Expenseclass::getExpName,keyword);
            iService.page(page,queryWrapper);
        }else
            iService.page(page);

        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<Expenseclass> addExpenseClass(@RequestBody Expenseclass expenseclass){
        boolean rs= iService.save(expenseclass);
        if(rs)return new JsonResult<Expenseclass>(expenseclass);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Expenseclass> updateExpenseClass(@RequestBody Expenseclass expenseclass){
        boolean rs= iService.updateById(expenseclass);
        if(rs)return new JsonResult<Expenseclass>(expenseclass);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Expenseclass> delExpenseClass(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Expenseclass> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除费别
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的费别");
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
    @GetMapping("/export")
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(value = "ids", required = false) String ids) {
        try {
            List<Expenseclass> list;

            // 如果传入了ids参数，则只导出选中的数据
            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iService.listByIds(idList);
            } else {
                // 否则导出全部数据
                list = iService.list();
            }

            String[] headers = {"ID", "费别编码", "费别名称"};
            List<String[]> dataList = new ArrayList<>();

            for (Expenseclass expenseclass : list) {
                String[] row = {
                        expenseclass.getId() != null ? expenseclass.getId().toString() : "",
                        expenseclass.getExpCode() != null ? expenseclass.getExpCode() : "",
                        expenseclass.getExpName() != null ? expenseclass.getExpName() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "费别列表", headers, dataList);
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

                Expenseclass expenseclass = new Expenseclass();
                expenseclass.setExpCode(row[0]);
                expenseclass.setExpName(row[1]);
                expenseclass.setDelMark(1);

                boolean saved = iService.save(expenseclass);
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
