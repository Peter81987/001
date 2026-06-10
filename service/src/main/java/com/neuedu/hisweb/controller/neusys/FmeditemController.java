package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Fmeditem;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.User;
import com.neuedu.hisweb.entity.vo.FmeditemVo;
import com.neuedu.hisweb.entity.vo.UserVo;
import com.neuedu.hisweb.service.IFmeditemService;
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
@RequestMapping("/fmeditem")
public class FmeditemController {

    @Autowired
    private IFmeditemService iService;

    // ... existing code ...

    @GetMapping("/page")
    public JsonResult<Page> getFmeditemPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                            @RequestParam(value = "count", defaultValue = "10") Integer count,
                                            @RequestParam(value = "keyword",required = false)String keyword,
                                            @RequestParam(value = "expClassId",required = false)String expClassId,
                                            @RequestParam(value = "dept",required = false)String dept,
                                            @RequestParam(value = "ctype",required = false)String ctype){
        Page<FmeditemVo> page=Page.of(pn,count);
        iService.selectPage(page,keyword,expClassId,dept,ctype);
        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<Fmeditem>addFmeditem(@RequestBody Fmeditem fmeditem){
        boolean rs= iService.save(fmeditem);
        if(rs)return new JsonResult<Fmeditem>(fmeditem);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<Fmeditem> updateUser(@RequestBody Fmeditem fmeditem){
        boolean rs= iService.updateById(fmeditem);
        if(rs)return new JsonResult<Fmeditem>(fmeditem);
        else return new JsonResult<>("修改失败");
    }



    @PostMapping("/del")
    public JsonResult<Fmeditem> delUser(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Fmeditem> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除医疗项目
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的医疗项目");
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
            List<Fmeditem> list;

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

            String[] headers = {"ID", "项目名称", "项目编码", "规格", "单价", "费用科目ID", "执行科室ID"};
            List<String[]> dataList = new ArrayList<>();

            for (Fmeditem fmeditem : list) {
                String[] row = {
                        fmeditem.getId() != null ? fmeditem.getId().toString() : "",
                        fmeditem.getItemName() != null ? fmeditem.getItemName() : "",
                        fmeditem.getItemCode() != null ? fmeditem.getItemCode() : "",
                        fmeditem.getFormat() != null ? fmeditem.getFormat() : "",
                        fmeditem.getPrice() != null ? fmeditem.getPrice().toString() : "",
                        fmeditem.getExpClassID() != null ? fmeditem.getExpClassID().toString() : "",
                        fmeditem.getDeptID() != null ? fmeditem.getDeptID().toString() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "医疗项目列表", headers, dataList);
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
                if (row.length < 3) continue;

                Fmeditem fmeditem = new Fmeditem();
                fmeditem.setItemName(row[0]);
                fmeditem.setItemCode(row[1]);
                if (row.length > 2 && !row[2].isEmpty()) {
                    fmeditem.setPrice(new java.math.BigDecimal(row[2]));
                }
                fmeditem.setExpClassID(1);
                fmeditem.setDelMark(1);

                boolean saved = iService.save(fmeditem);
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


