package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.UserBehavior;
import org.example.minsubooking.mapper.UserBehaviorMapper;
import org.example.minsubooking.service.UserBehaviorService;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class UserBehaviorServiceImpl extends ServiceImpl<UserBehaviorMapper, UserBehavior>
        implements UserBehaviorService {

    private static final Set<String> SUPPORTED_TYPES = Set.of("VIEW", "FAVORITE", "ORDER");

    @Override
    public boolean record(Long userId, Long homestayId, String behaviorType) {
        if (userId == null || homestayId == null || !SUPPORTED_TYPES.contains(behaviorType)) {
            return false;
        }
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setHomestayId(homestayId);
        behavior.setBehaviorType(behaviorType);
        return save(behavior);
    }
}
