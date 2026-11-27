package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.RoomType;
import org.example.minsubooking.mapper.RoomTypeMapper;
import org.example.minsubooking.service.RoomTypeService;
import org.springframework.stereotype.Service;

@Service
public class RoomTypeServiceImpl extends ServiceImpl<RoomTypeMapper, RoomType>
        implements RoomTypeService {
}
