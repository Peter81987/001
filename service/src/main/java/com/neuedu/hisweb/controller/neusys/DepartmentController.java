package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Department;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.vo.DepartmentVo;
import com.neuedu.hisweb.service.IDepartmentService;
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
 * @since 2023-07-29
 */
@RestController
@RequestMapping("/department")
public class DepartmentController {
    @Autowired
    private IDepartmentService iDepartmentService;

    @GetMapping("/page")
    public JsonResult<Page> getDepartmentPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                              @RequestParam(value = "count", defaultValue = "10") Integer count,
                                              @RequestParam(value = "keyword",required = false)String keyword,
                                              @RequestParam(value = "ctype",required = false)String ctype,
                                              @RequestParam(value = "dtype",required = false)String dtype){
        Page<DepartmentVo> page=Page.of(pn,count);
        iDepartmentService.selectPage(page,keyword,dtype,ctype);
        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<Department>addDepartment(@RequestBody Department department){
        boolean rs= iDepartmentService.save(department);
        if(rs)return new JsonResult<Department>(department);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Department> updateDepartment(@RequestBody Department department){
        boolean rs= iDepartmentService.updateById(department);
        if(rs)return new JsonResult<Department>(department);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<Department> delDepartment(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iDepartmentService.removeById(id);
        if(rs){
            JsonResult<Department> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除科室
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的科室");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iDepartmentService.removeByIds(ids);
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
            List<Department> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iDepartmentService.listByIds(idList);
            } else {
                list = iDepartmentService.list();
            }

            String[] headers = {"ID", "科室编码", "科室名称"};
            List<String[]> dataList = new ArrayList<>();

            for (Department dept : list) {
                String[] row = {
                        dept.getId() != null ? dept.getId().toString() : "",
                        dept.getDeptCode() != null ? dept.getDeptCode() : "",
                        dept.getDeptName() != null ? dept.getDeptName() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "科室列表", headers, dataList);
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

                Department department = new Department();
                department.setDeptCode(row[0]);
                department.setDeptName(row[1]);
                department.setDelMark(1);

                boolean saved = iDepartmentService.save(department);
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
