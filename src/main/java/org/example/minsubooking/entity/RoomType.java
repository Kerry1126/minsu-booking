package org.example.minsubooking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("room_type")
public class RoomType {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long homestayId;

    private String name;

    private String description;

    private String bedType;

    private Integer maxGuests;

    private BigDecimal area;

    private BigDecimal price;

    private String coverImage;

    private Integer totalCount;

    @TableField(exist = false)
    private Integer availableRoomCount;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
