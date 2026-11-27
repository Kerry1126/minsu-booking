package org.example.minsubooking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A room's availability for one calendar day. One physical room has one unit
 * of stock per day; version is used for compare-and-swap stock deduction.
 */
@Data
@TableName("room_inventory")
public class RoomInventory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private LocalDate inventoryDate;

    private Integer stock;

    private Integer version;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
