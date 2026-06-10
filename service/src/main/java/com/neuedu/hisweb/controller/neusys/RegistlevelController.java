package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantType;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Registlevel;
import com.neuedu.hisweb.service.IConstantTypeService;
import com.neuedu.hisweb.service.IRegistlevelService;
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
@RequestMapping("/registlevel")
public class RegistlevelController {

    @Autowired
    private IRegistlevelService iRegistlevelService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getRegistlevelPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                               @RequestParam(value = "count", defaultValue = "10") Integer count,
                                               @RequestParam(value = "keyword",required = false)String keyword){
        Page<Registlevel> page=Page.of(pn,count);
        iRegistlevelService.selectPage(page,keyword);
        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<Registlevel> addConstantType(@RequestBody Registlevel registlevel){
        boolean rs= iRegistlevelService.save(registlevel);
        if(rs)return new JsonResult<Registlevel>(registlevel);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Registlevel> updateConstantType(@RequestBody Registlevel registlevel){
        boolean rs= iRegistlevelService.updateById(registlevel);
        if(rs)return new JsonResult<Registlevel>(registlevel);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Registlevel> delConstantType(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iRegistlevelService.removeById(id);
        if(rs){
            JsonResult<Registlevel> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除挂号级别
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的挂号级别");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iRegistlevelService.removeByIds(ids);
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
            List<Registlevel> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iRegistlevelService.listByIds(idList);
            } else {
                list = iRegistlevelService.list();
            }

            String[] headers = {"ID", "号别编码", "号别名称", "显示顺序", "挂号费", "挂号限额"};
            List<String[]> dataList = new ArrayList<>();

            for (Registlevel registlevel : list) {
                String[] row = {
                        registlevel.getId() != null ? registlevel.getId().toString() : "",
                        registlevel.getRegistCode() != null ? registlevel.getRegistCode() : "",
                        registlevel.getRegistName() != null ? registlevel.getRegistName() : "",
                        registlevel.getSequenceNo() != null ? registlevel.getSequenceNo().toString() : "",
                        registlevel.getRegistFee() != null ? registlevel.getRegistFee().toString() : "",
                        registlevel.getRegistQuota() != null ? registlevel.getRegistQuota().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "挂号级别列表", headers, dataList);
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

                Registlevel registlevel = new Registlevel();
                registlevel.setRegistCode(row[0]);
                registlevel.setRegistName(row[1]);
                if (row.length > 2 && !row[2].isEmpty()) {
                    registlevel.setSequenceNo(Integer.parseInt(row[2]));
                }
                if (row.length > 3 && !row[3].isEmpty()) {
                    registlevel.setRegistFee(new java.math.BigDecimal(row[3]));
                }
                if (row.length > 4 && !row[4].isEmpty()) {
                    registlevel.setRegistQuota(Integer.parseInt(row[4]));
                }
                registlevel.setDelMark(1);

                boolean saved = iRegistlevelService.save(registlevel);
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


