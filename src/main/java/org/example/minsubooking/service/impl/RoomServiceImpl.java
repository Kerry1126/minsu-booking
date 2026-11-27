package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.Room;
import org.example.minsubooking.mapper.RoomMapper;
import org.example.minsubooking.service.RoomService;
import org.springframework.stereotype.Service;

@Service
public class RoomServiceImpl extends ServiceImpl<RoomMapper, Room>
        implements RoomService {
}
