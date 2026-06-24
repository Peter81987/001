package com.neuedu.hisweb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

@Data
@TableName("checkapply")
public class Checkapply implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    private Integer medicalID;

    private Integer registID;

    private Integer itemID;

    private String name;

    private String objective;

    private String position;

    private Integer isUrgent;

    private Integer num;

    private String creationTime;

    private Integer doctorID;

    private Integer checkOperID;

    private Integer resultOperID;

    private String checkTime;

    private String result;

    private String resultTime;

    private Integer state;

    private Integer recordType;

    @Override
    public String toString() {
        return "Checkapply{" +
                "id=" + id +
                ", medicalID=" + medicalID +
                ", registID=" + registID +
                ", itemID=" + itemID +
                ", name='" + name + '\'' +
                ", objective='" + objective + '\'' +
                ", position='" + position + '\'' +
                ", isUrgent=" + isUrgent +
                ", num=" + num +
                ", creationTime='" + creationTime + '\'' +
                ", doctorID=" + doctorID +
                ", checkOperID=" + checkOperID +
                ", resultOperID=" + resultOperID +
                ", checkTime='" + checkTime + '\'' +
                ", result='" + result + '\'' +
                ", resultTime='" + resultTime + '\'' +
                ", state=" + state +
                ", recordType=" + recordType +
                '}';
    }
}
