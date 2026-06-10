package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantType;
import com.neuedu.hisweb.entity.Disease;
import com.neuedu.hisweb.entity.Disecategory;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.vo.DiseaseVo;
import com.neuedu.hisweb.entity.vo.DisecategoryVo;
import com.neuedu.hisweb.service.IDiseaseService;
import com.neuedu.hisweb.service.IDisecategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import org.springframework.stereotype.Controller;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author lynn
 * @since 2023-07-31
 */
@RestController
@RequestMapping("/disecategory")
public class DisecategoryController {
    @Autowired
    private IDisecategoryService iService;

    @GetMapping("/page")
    public JsonResult<Page> getConstantPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                            @RequestParam(value = "count", defaultValue = "10") Integer count,
                                            @RequestParam(value = "keyword",required = false)String keyword,
                                            @RequestParam(value = "ctype",required = false)String ctype){
        Page<DisecategoryVo> page=Page.of(pn,count);
        iService.selectPage(page,keyword,ctype);
        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<Disecategory> addSettlecategory(@RequestBody Disecategory disecategory){
        boolean rs= iService.save(disecategory);
        if(rs)return new JsonResult<Disecategory>(disecategory);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Disecategory> updateSettlecategory(@RequestBody Disecategory disecategory){
        boolean rs= iService.updateById(disecategory);
        if(rs)return new JsonResult<Disecategory>(disecategory);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Disease> delSettlecategory(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Disease> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }
    /**
     * 批量删除疾病分类
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的疾病分类");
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
            List<Disecategory> list;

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

            String[] headers = {"ID", "分类编码", "分类名称", "显示顺序", "疾病类型"};
            List<String[]> dataList = new ArrayList<>();

            for (Disecategory disecategory : list) {
                String[] row = {
                        disecategory.getId() != null ? disecategory.getId().toString() : "",
                        disecategory.getDicaCode() != null ? disecategory.getDicaCode() : "",
                        disecategory.getDicaName() != null ? disecategory.getDicaName() : "",
                        disecategory.getSequenceNo() != null ? disecategory.getSequenceNo().toString() : "",
                        disecategory.getDicaType() != null ? disecategory.getDicaType().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "疾病分类列表", headers, dataList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

// ... existing code ...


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
                if (row.length < 3) continue;

                Disecategory disecategory = new Disecategory();
                disecategory.setDicaCode(row[0]);
                disecategory.setDicaName(row[1]);
                try {
                    disecategory.setSequenceNo(Integer.parseInt(row[2]));
                } catch (NumberFormatException e) {
                    disecategory.setSequenceNo(0);
                }
                disecategory.setDicaType(14); // 默认疾病类型ID
                disecategory.setDelMark(1);

                boolean saved = iService.save(disecategory);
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

