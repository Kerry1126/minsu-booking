package org.example.minsubooking.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.minsubooking.entity.UserBehavior;

public interface UserBehaviorService extends IService<UserBehavior> {

    boolean record(Long userId, Long homestayId, String behaviorType);
}
