package org.example.minsubooking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.minsubooking.entity.Order;

import java.time.LocalDate;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("""
            SELECT COUNT(*) FROM orders
            WHERE room_id = #{roomId}
              AND status IN ('PENDING', 'PAID', 'CONFIRMED', 'COMPLETED')
              AND check_in_date <= #{inventoryDate}
              AND check_out_date > #{inventoryDate}
            """)
    long countOccupyingOrdersOnDate(@Param("roomId") Long roomId,
                                    @Param("inventoryDate") LocalDate inventoryDate);
}
