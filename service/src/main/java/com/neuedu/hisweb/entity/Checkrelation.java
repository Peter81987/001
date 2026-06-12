package com.neuedu.hisweb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

@Data
@TableName("checkrelation")
public class Checkrelation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    private Integer checkProjID;

    private Integer checkTempID;

    private String position;

    @Override
    public String toString() {
        return "Checkrelation{" +
                "id=" + id +
                ", checkProjID=" + checkProjID +
                ", checkTempID=" + checkTempID +
                ", position='" + position + '\'' +
                '}';
    }
}
