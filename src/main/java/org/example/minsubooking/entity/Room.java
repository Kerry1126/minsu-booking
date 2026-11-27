package org.example.minsubooking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

import java.time.LocalDateTime;

@Data
@TableName("room")
public class Room {

    @TableId(type = IdType.AUTO)
    private Long id;


    private Long roomTypeId;

    private Long homestayId;

    private String roomNumber;
private BigDecimal price;

private Integer maxGuests;
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
