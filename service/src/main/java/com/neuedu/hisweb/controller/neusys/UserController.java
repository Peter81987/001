package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.User;
import com.neuedu.hisweb.entity.vo.UserVo;
import com.neuedu.hisweb.service.IUserService;
import com.neuedu.hisweb.utils.ExcelUtils;
import com.neuedu.hisweb.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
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
 * @since 2023-07-17
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private IUserService iUserService;

    @PostMapping("/login")
    public JsonResult<User> login(HttpServletRequest request, @RequestBody User user){
        String uname = user.getUserName();
        String pwd = user.getPassword();

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUserName, uname).eq(User::getPassword,pwd).eq(User::getDelMark,1);

        user= iUserService.getOne(wrapper);
        JsonResult<User> jsonResult;
        if (user == null) {
            jsonResult= new JsonResult<User>("用户名或密码不正确！");
        }else {
            request.getSession().setAttribute("user", user);
            jsonResult = new JsonResult<>(user, JwtUtils.sign(user));
        }
        return jsonResult;
    }

    @PostMapping("/logout")
    public JsonResult<User> logout(HttpServletRequest request){
        request.getSession().removeAttribute("user");
        request.getSession().invalidate();
        JsonResult<User> jsonResult=new JsonResult<>(null,"");
        return jsonResult;
    }

    @GetMapping("/page")
    public JsonResult<Page> getUserPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                        @RequestParam(value = "count", defaultValue = "10") Integer count,
                                        @RequestParam(value = "keyword",required = false)String keyword,
                                        @RequestParam(value = "userType",required = false)String userType,
                                        @RequestParam(value = "dept",required = false)String dept,
                                        @RequestParam(value = "docType",required = false)String docType){
        Page<UserVo> page=Page.of(pn,count);
        iUserService.selectPage(page,keyword,userType,dept,docType);
        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<User>addUser(@RequestBody User user){
        user.setPassword("123456");
        boolean rs= iUserService.save(user);
        if(rs)return new JsonResult<User>(user);
        else return new JsonResult<>("添加失败");
    }

    @PostMapping("/update")
    public JsonResult<User> updateUser(@RequestBody User user){
        boolean rs= iUserService.updateById(user);
        if(rs)return new JsonResult<User>(user);
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/changePwd")
    public JsonResult<User> updateChangePwd(@RequestParam(value = "uid",required = true) Integer uid,
                                            @RequestParam(value = "oldPwd",required = true) String oldPwd,
                                            @RequestParam(value = "newPwd",required = true) String newPwd){
        boolean rs= iUserService.updatePwd(uid,oldPwd,newPwd);
        if(rs){
            JsonResult<User> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("修改失败");
    }

    @PostMapping("/del")
    public JsonResult<User> delUser(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iUserService.removeById(id);
        if(rs){
            JsonResult<User> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("删除失败");
    }

    /**
     * 批量删除用户
     */
    @PostMapping("/batchDel")
    public JsonResult<String> batchDelete(@RequestBody List<Integer> ids) {
        System.out.println("批量删除接口被调用，ids: " + ids);
        if (ids == null || ids.isEmpty()) {
            System.out.println("ids为空");
            return new JsonResult<>("请选择要删除的用户");
        }
        System.out.println("开始删除，数量: " + ids.size());
        boolean success = iUserService.removeByIds(ids);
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
            List<UserVo> list;

            if (ids != null && !ids.isEmpty()) {
                String[] idArray = ids.split(",");
                List<Integer> idList = new ArrayList<>();
                for (String id : idArray) {
                    idList.add(Integer.parseInt(id.trim()));
                }
                // UserVo需要使用自定义查询，这里先获取全部再过滤
                List<User> users = iUserService.listByIds(idList);
                list = new ArrayList<>();
                for (User user : users) {
                    UserVo vo = new UserVo();
                    vo.setId(user.getId());
                    vo.setUserName(user.getUserName());
                    vo.setRealName(user.getRealName());
                    vo.setUseTypeName(user.getUseType() != null ? user.getUseType().toString() : "");
                    vo.setDocTitle(user.getDocTitleID() != null ? user.getDocTitleID().toString() : "");
                    vo.setDept(user.getDeptID() != null ? user.getDeptID().toString() : "");
                    vo.setIsScheduling(user.getIsScheduling() != null ? user.getIsScheduling().toString() : "");
                    vo.setRegistLe(user.getRegistLeID() != null ? user.getRegistLeID().toString() : "");
                    list.add(vo);
                }
            } else {
                list = iUserService.selectPage(Page.of(1, Integer.MAX_VALUE), null, null, null, null).getRecords();
            }

            String[] headers = {"ID", "用户名", "姓名", "用户类型", "医生职称", "所在科室", "是否排班", "挂号级别"};
            List<String[]> dataList = new ArrayList<>();

            for (UserVo user : list) {
                String[] row = {
                        user.getId() != null ? user.getId().toString() : "",
                        user.getUserName() != null ? user.getUserName() : "",
                        user.getRealName() != null ? user.getRealName() : "",
                        user.getUseTypeName() != null ? user.getUseTypeName() : "",
                        user.getDocTitle() != null ? user.getDocTitle() : "",
                        user.getDept() != null ? user.getDept() : "",
                        user.getIsScheduling() != null ? user.getIsScheduling() : "",
                        user.getRegistLe() != null ? user.getRegistLe() : ""
                };
                dataList.add(row);
            }

            ExcelUtils.exportExcel(response, "用户列表", headers, dataList);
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

                User user = new User();
                user.setUserName(row[0]);
                user.setRealName(row[1]);
                user.setPassword("123456"); // 默认密码
                user.setDelMark(1);

                boolean saved = iUserService.save(user);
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
