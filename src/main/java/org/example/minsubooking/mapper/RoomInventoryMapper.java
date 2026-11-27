package org.example.minsubooking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.example.minsubooking.entity.RoomInventory;

import java.time.LocalDate;

@Mapper
public interface RoomInventoryMapper extends BaseMapper<RoomInventory> {

    @Insert("""
            INSERT IGNORE INTO room_inventory (room_id, inventory_date, stock, version)
            VALUES (#{roomId}, #{inventoryDate}, #{stock}, 0)
            """)
    int insertIfAbsent(@Param("roomId") Long roomId,
                       @Param("inventoryDate") LocalDate inventoryDate,
                       @Param("stock") int stock);

    @Select("""
            SELECT * FROM room_inventory
            WHERE room_id = #{roomId} AND inventory_date = #{inventoryDate}
            """)
    RoomInventory findByRoomAndDate(@Param("roomId") Long roomId,
                                    @Param("inventoryDate") LocalDate inventoryDate);

    @Update("""
            UPDATE room_inventory
            SET stock = stock - 1, version = version + 1
            WHERE room_id = #{roomId}
              AND inventory_date = #{inventoryDate}
              AND stock > 0
              AND version = #{version}
            """)
    int deductWithVersion(@Param("roomId") Long roomId,
                          @Param("inventoryDate") LocalDate inventoryDate,
                          @Param("version") int version);

    @Update("""
            UPDATE room_inventory
            SET stock = LEAST(stock + 1, 1), version = version + 1
            WHERE room_id = #{roomId} AND inventory_date = #{inventoryDate}
            """)
    int restoreOne(@Param("roomId") Long roomId,
                   @Param("inventoryDate") LocalDate inventoryDate);
}
