package com.neuedu.hisweb.controller.neudoc;

import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.mapper.DrugsMapper;
import com.neuedu.hisweb.mapper.DrugsTemplateMapper;
import com.neuedu.hisweb.mapper.DrugsDetailedMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
            @RequestParam(defaultValue = "20") int limit) {
        List<Map<String, Object>> list = drugsMapper.selectCommonDrugs(limit);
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
            @RequestParam(defaultValue = "50") int limit) {
        List<Map<String, Object>> list = drugsMapper.searchDrugs(keyword, limit);
        JsonResult<List<Map<String, Object>>> result = new JsonResult<>();
        result.setResult(true);
        result.setData(list);
        return result;
    }

    /**
     * 获取处方模板列表
     */
    @GetMapping("/template/list")
    public JsonResult<List<Map<String, Object>>> getTemplateList() {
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
}
