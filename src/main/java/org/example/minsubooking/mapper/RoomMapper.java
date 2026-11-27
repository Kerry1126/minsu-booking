package org.example.minsubooking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.minsubooking.entity.Room;

@Mapper
public interface RoomMapper extends BaseMapper<Room> {

    @Select("SELECT * FROM room WHERE id = #{roomId} FOR UPDATE")
    Room selectByIdForUpdate(@Param("roomId") Long roomId);
}
