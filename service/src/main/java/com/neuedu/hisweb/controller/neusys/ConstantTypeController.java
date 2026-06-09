package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantType;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.IConstantTypeService;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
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
 * @since 2023-07-25
 */
@RestController
@RequestMapping("/constant")
public class ConstantTypeController {

    @Autowired
    private IConstantTypeService iConstantTypeService;

    @GetMapping("/page")
    public JsonResult<Page> getConstantPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                            @RequestParam(value = "count", defaultValue = "10") Integer count,
                                            @RequestParam(value = "keyword",required = false)String keyword){
        Page<ConstantType> page=Page.of(pn,count);
        if(keyword!=null){
            LambdaQueryWrapper<ConstantType> queryWrapper=new LambdaQueryWrapper<>();
            queryWrapper.like(ConstantType::getConstantTypeName,keyword)
                    .or().like(ConstantType::getConstantTypeCode,keyword);
            iConstantTypeService.page(page,queryWrapper);
        }else
            iConstantTypeService.page(page);

        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<ConstantType> addConstantType(@RequestBody ConstantType constantType){
        boolean rs= iConstantTypeService.save(constantType);
        if(rs)return new JsonResult<ConstantType>(constantType);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<ConstantType> updateConstantType(@RequestBody ConstantType constantType){
        boolean rs= iConstantTypeService.updateById(constantType);
        if(rs)return new JsonResult<ConstantType>(constantType);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<ConstantType> delConstantType(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iConstantTypeService.removeById(id);
        if(rs){
            JsonResult<ConstantType> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除字典类型
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的字典类型");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iConstantTypeService.removeByIds(ids);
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
            List<ConstantType> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iConstantTypeService.listByIds(idList);
            } else {
                list = iConstantTypeService.list();
            }

            String[] headers = {"ID", "类别编码", "类别名称"};
            List<String[]> dataList = new ArrayList<>();

            for (ConstantType constantType : list) {
                String[] row = {
                        constantType.getId() != null ? constantType.getId().toString() : "",
                        constantType.getConstantTypeCode() != null ? constantType.getConstantTypeCode() : "",
                        constantType.getConstantTypeName() != null ? constantType.getConstantTypeName() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "字典类别列表", headers, dataList);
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

                ConstantType constantType = new ConstantType();
                constantType.setConstantTypeCode(row[0]);
                constantType.setConstantTypeName(row[1]);

                boolean saved = iConstantTypeService.save(constantType);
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
