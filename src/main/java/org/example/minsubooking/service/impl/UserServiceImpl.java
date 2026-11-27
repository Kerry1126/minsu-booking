package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.User;
import org.example.minsubooking.mapper.UserMapper;
import org.example.minsubooking.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {
}
