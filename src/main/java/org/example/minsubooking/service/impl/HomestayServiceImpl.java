package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.Homestay;
import org.example.minsubooking.mapper.HomestayMapper;
import org.example.minsubooking.service.HomestayService;
import org.springframework.stereotype.Service;

@Service
public class HomestayServiceImpl extends ServiceImpl<HomestayMapper, Homestay>
        implements HomestayService {
}
