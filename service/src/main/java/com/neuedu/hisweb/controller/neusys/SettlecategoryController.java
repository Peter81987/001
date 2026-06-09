package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Settlecategory;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.ISettlecategoryService;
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
@RequestMapping("/settlecategory")
public class SettlecategoryController {

    @Autowired
    private ISettlecategoryService iService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getConstantPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                            @RequestParam(value = "count", defaultValue = "10") Integer count,
                                            @RequestParam(value = "keyword",required = false)String keyword){
        Page<Settlecategory> page=Page.of(pn,count);
        LambdaQueryWrapper<Settlecategory> queryWrapper=new LambdaQueryWrapper<>();
        if(keyword!=null){
            queryWrapper.like(Settlecategory::getSettleCode,keyword)
                    .or().like(Settlecategory::getSettleName,keyword);
        }
        queryWrapper.orderByAsc(Settlecategory::getSequenceNo);
        iService.page(page);

        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<Settlecategory> addSettlecategory(@RequestBody Settlecategory settlecategory){
        boolean rs= iService.save(settlecategory);
        if(rs)return new JsonResult<Settlecategory>(settlecategory);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Settlecategory> updateSettlecategory(@RequestBody Settlecategory settlecategory){
        boolean rs= iService.updateById(settlecategory);
        if(rs)return new JsonResult<Settlecategory>(settlecategory);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Settlecategory> delSettlecategory(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Settlecategory> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除结算类别
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的结算类别");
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
            List<Settlecategory> list;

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

            String[] headers = {"ID", "结算编码", "结算名称", "序号"};
            List<String[]> dataList = new ArrayList<>();

            for (Settlecategory settlecategory : list) {
                String[] row = {
                        settlecategory.getId() != null ? settlecategory.getId().toString() : "",
                        settlecategory.getSettleCode() != null ? settlecategory.getSettleCode() : "",
                        settlecategory.getSettleName() != null ? settlecategory.getSettleName() : "",
                        settlecategory.getSequenceNo() != null ? settlecategory.getSequenceNo().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "结算类别列表", headers, dataList);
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

                Settlecategory settlecategory = new Settlecategory();
                settlecategory.setSettleCode(row[0]);
                settlecategory.setSettleName(row[1]);
                if (row.length > 2 && !row[2].isEmpty()) {
                    settlecategory.setSequenceNo(Integer.parseInt(row[2]));
                }
                settlecategory.setDelMark(1);

                boolean saved = iService.save(settlecategory);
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
