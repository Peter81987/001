package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.DrugsDetailed;
import com.neuedu.hisweb.entity.DrugsTemplate;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.mapper.DrugsMapper;
import com.neuedu.hisweb.mapper.DrugsTemplateMapper;
import com.neuedu.hisweb.mapper.DrugsDetailedMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 门诊医生-药品及处方模板
 */
@RestController
@RequestMapping("/neudoc/drugs")
@CrossOrigin
public class DrugsController {

    @Autowired
    private DrugsMapper drugsMapper;

    @Autowired
    private DrugsTemplateMapper drugsTemplateMapper;

    @Autowired
    private DrugsDetailedMapper drugsDetailedMapper;

    /**
     * 获取常用药品列表（西药+中成药，前20条）
     */
    @GetMapping("/common")
    public JsonResult<List<Map<String, Object>>> getCommonDrugs(
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) Integer drugType) {
        List<Map<String, Object>> list;
        if (drugType != null && drugType == 3) {
            list = drugsMapper.selectCommonHerbal(limit);
        } else {
            list = drugsMapper.selectCommonDrugs(limit);
        }
        JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 搜索药品（按名称/助记码/编码）
     */
    @GetMapping("/search")
    public JsonResult<List<Map<String, Object>>> searchDrugs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Integer drugType) {
        List<Map<String, Object>> list;
        if (drugType != null && drugType == 3) {
            list = drugsMapper.searchHerbal(keyword, limit);
        } else {
            list = drugsMapper.searchDrugs(keyword, limit);
        }
        JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 获取处方模板列表
     */
    @GetMapping("/template/list")
    public JsonResult<List<Map<String, Object>>> getTemplateList(
            @RequestParam(required = false) Integer prescriptionType) {
        List<Map<String, Object>> list = drugsTemplateMapper.selectTemplateList();
        JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 获取处方模板明细
     */
    @GetMapping("/template/detail")
    public JsonResult<List<Map<String, Object>>> getTemplateDetail(
            @RequestParam Integer templateID) {
        List<Map<String, Object>> list = drugsDetailedMapper.selectTemplateDetails(templateID);
        JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 保存处方模板
     */
    @PostMapping("/template/save")
    public JsonResult<String> saveTemplate(@RequestBody Map<String, Object> params) {
        try {
            DrugsTemplate template = new DrugsTemplate();
            template.setName((String) params.get("Name"));
            template.setScope(String.valueOf(params.get("Scope")));
            template.setCreationTime(LocalDateTime.now());
            drugsTemplateMapper.insert(template);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("保存成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("保存失败：" + e.getMessage());
        }
    }

    /**
     * 修改处方模板
     */
    @PostMapping("/template/update")
    public JsonResult<String> updateTemplate(@RequestBody Map<String, Object> params) {
        try {
            Integer id = (Integer) params.get("ID");
            DrugsTemplate template = drugsTemplateMapper.selectById(id);
            if (template == null) {
                return new JsonResult<>("模板不存在");
            }
            if (params.get("Name") != null) template.setName((String) params.get("Name"));
            if (params.get("Scope") != null) template.setScope(String.valueOf(params.get("Scope")));
            drugsTemplateMapper.updateById(template);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("修改成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("修改失败：" + e.getMessage());
        }
    }

    /**
     * 删除处方模板
     */
    @PostMapping("/template/del")
    public JsonResult<String> delTemplate(@RequestParam Integer id) {
        try {
            drugsTemplateMapper.deleteById(id);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除失败：" + e.getMessage());
        }
    }

    /**
     * 添加模板药品
     */
    @PostMapping("/template/item/add")
    public JsonResult<String> addTemplateItem(@RequestBody Map<String, Object> params) {
        try {
            DrugsDetailed detailed = new DrugsDetailed();
            detailed.setDrugsTempID((Integer) params.get("templateID"));
            detailed.setDrugsID((Integer) params.get("drugsID"));
            detailed.setDrugsUsage((String) params.get("drugsUsage"));
            detailed.setDosage((String) params.get("dosage"));
            detailed.setFrequency((String) params.get("frequency"));
            drugsDetailedMapper.insert(detailed);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("添加成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("添加失败：" + e.getMessage());
        }
    }

    /**
     * 删除模板药品
     */
    @PostMapping("/template/item/del")
    public JsonResult<String> delTemplateItem(@RequestParam Integer id) {
        try {
            drugsDetailedMapper.deleteById(id);
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            result.setData("删除成功");
            return result;
        } catch (Exception e) {
            return new JsonResult<>("删除失败：" + e.getMessage());
        }
    }
}
