package com.neuedu.hisweb.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

@Data
@TableName("checktemplate")
public class Checktemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "ID", type = IdType.AUTO)
    private Integer id;

    private String name;

    private Integer userID;

    private String creationTime;

    private String scope;

    private Integer recordType;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @TableLogic
    private Integer delMark;

    @Override
    public String toString() {
        return "Checktemplate{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", userID=" + userID +
                ", creationTime='" + creationTime + '\'' +
                ", scope='" + scope + '\'' +
                ", recordType=" + recordType +
                ", delMark=" + delMark +
                '}';
    }
}
