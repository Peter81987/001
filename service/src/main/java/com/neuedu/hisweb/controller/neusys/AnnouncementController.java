package com.neuedu.hisweb.controller.neusys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Announcement;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.IAnnouncementService;
import com.neuedu.hisweb.utils.ExcelUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 公告管理控制器
 * 提供公告的增删改查 REST API
 *
 * @author teacher
 * @since 2024-01-01
 */
@RestController
@RequestMapping("/announcement")
public class AnnouncementController {

    @Autowired
    private IAnnouncementService announcementService;

    /**
     * 分页查询公告列表（支持关键词搜索）
     *
     * @param pn      当前页码（默认第1页）
     * @param count   每页记录数（默认10条）
     * @param keyword 搜索关键词（可选，模糊匹配标题）
     * @return 分页数据
     */
    @GetMapping("/page")
    public JsonResult<Page<Announcement>> getPage(
            @RequestParam(value = "pn", defaultValue = "1") Integer pn,
            @RequestParam(value = "count", defaultValue = "10") Integer count,
            @RequestParam(value = "keyword", required = false) String keyword) {

        Page<Announcement> page = Page.of(pn, count);

        if (keyword != null && !keyword.trim().isEmpty()) {
            LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(Announcement::getTitle, keyword)
                    .orderByDesc(Announcement::getCreateTime);
            announcementService.page(page, wrapper);
        } else {
            LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
            wrapper.orderByDesc(Announcement::getCreateTime);
            announcementService.page(page, wrapper);
        }

        return new JsonResult<>(page);
    }

    /**
     * 新增公告
     */
    @PostMapping("/add")
    public JsonResult<Announcement> add(@RequestBody Announcement announcement) {
        boolean success = announcementService.save(announcement);
        if (success) {
            return new JsonResult<>(announcement);
        } else {
            return new JsonResult<>("添加失败");
        }
    }

    /**
     * 更新公告
     */
    @PostMapping("/update")
    public JsonResult<Announcement> update(@RequestBody Announcement announcement) {
        boolean success = announcementService.updateById(announcement);
        if (success) {
            return new JsonResult<>(announcement);
        } else {
            return new JsonResult<>("修改失败");
        }
    }

    /**
     * 删除公告（逻辑删除，将 delMark 从 1 改为 0）
     */
    @PostMapping("/del")
    public JsonResult<String> delete(@RequestParam(value = "id") Integer id) {
        boolean success = announcementService.removeById(id);
        if (success) {
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            return result;
        } else {
            return new JsonResult<>("删除失败");
        }
    }

    /**
     * 批量删除公告
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            return new JsonResult<>("请选择要删除的公告");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = announcementService.removeByIds(ids);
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
            List<Announcement> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                list = announcementService.listByIds(idList);
            } else {
                list = announcementService.list();
            }

            String[] headers = {"ID", "公告标题", "公告内容", "创建时间"};
            List<String[]> dataList = new ArrayList<>();

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (Announcement announcement : list) {
                String[] row = {
                        announcement.getId().toString(),
                        announcement.getTitle(),
                        announcement.getContent(),
                        announcement.getCreateTime() != null ?
                                announcement.getCreateTime().format(formatter) : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "公告列表", headers, dataList);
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
                return new JsonResult<>("文件不能为空");
            }

            List<String[]> dataList = ExcelUtils.importExcel(file, 1);
            if (dataList.isEmpty()) {
                return new JsonResult<>("Excel文件中没有数据");
            }

            int successCount = 0;

            for (String[] row : dataList) {
                if (row.length < 2) continue;

                Announcement announcement = new Announcement();
                announcement.setTitle(row[0]);
                announcement.setContent(row[1]);
                announcement.setCreateTime(LocalDateTime.now());
                announcement.setDelMark(1);

                boolean saved = announcementService.save(announcement);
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
            return new JsonResult<>("导入失败：" + e.getMessage());
        }
    }
}
