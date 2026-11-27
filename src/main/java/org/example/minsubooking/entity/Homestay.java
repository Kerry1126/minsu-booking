package org.example.minsubooking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("homestay")
public class Homestay {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String address;

    private String coverImage;

    private BigDecimal price;

    private BigDecimal score;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;}
