package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("base_location")
public class BaseLocation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String address;
    private String description;
    private String image;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
