package com.neuedu.hisweb.controller.neusys;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.ConstantItem;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.vo.ConstantItemVo;
import com.neuedu.hisweb.service.IConstantItemService;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
 * @since 2023-07-26
 */
@RestController
@RequestMapping("/constantitem")
public class ConstantItemController {
    @Autowired
    private IConstantItemService iConstantItemService;

    @GetMapping("/page")
    public JsonResult<Page> getConstantItemPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                            @RequestParam(value = "count", defaultValue = "10") Integer count,
                                            @RequestParam(value = "keyword",required = false)String keyword,
                                            @RequestParam(value = "ctype",required = false)String ctype){
        Page<ConstantItemVo> page=Page.of(pn,count);
        iConstantItemService.selectPage(page,keyword,ctype);
        return new JsonResult<Page>(page);
    }


    @PostMapping("/add")
    public JsonResult<ConstantItem>addConstantItem(@RequestBody ConstantItem constantItem){
        boolean rs= iConstantItemService.save(constantItem);
        if(rs)return new JsonResult<ConstantItem>(constantItem);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<ConstantItem> updateConstantItem(@RequestBody ConstantItem constantitem){
        boolean rs= iConstantItemService.updateById(constantitem);
        if(rs)return new JsonResult<ConstantItem>(constantitem);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<ConstantItem> delConstantItem(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iConstantItemService.removeById(id);
        if(rs){
            JsonResult<ConstantItem> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }
    /**
     * 批量删除字典项
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的字典项");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iConstantItemService.removeByIds(ids);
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
            List<ConstantItem> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = iConstantItemService.listByIds(idList);
            } else {
                list = iConstantItemService.list();
            }

            String[] headers = {"ID", "类别ID", "项编码", "项名称"};
            List<String[]> dataList = new ArrayList<>();

            for (ConstantItem item : list) {
                String[] row = {
                        item.getId() != null ? item.getId().toString() : "",
                        item.getConstantTypeID() != null ? item.getConstantTypeID().toString() : "",
                        item.getConstantCode() != null ? item.getConstantCode() : "",
                        item.getConstantName() != null ? item.getConstantName() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "字典项列表", headers, dataList);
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

                ConstantItem constantItem = new ConstantItem();
                constantItem.setConstantTypeID(1); // 默认类别ID，可根据实际情况调整
                constantItem.setConstantCode(row[0]);
                constantItem.setConstantName(row[1]);
                constantItem.setDelMark(1);

                boolean saved = iConstantItemService.save(constantItem);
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

