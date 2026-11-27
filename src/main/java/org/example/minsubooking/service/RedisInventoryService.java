package org.example.minsubooking.service;

import org.example.minsubooking.entity.RoomInventory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Redis is an optional first gate. Its atomic Lua decrement absorbs burst
 * traffic, while MySQL's versioned update remains the final authority.
 */
@Service
public class RedisInventoryService {

    private static final DefaultRedisScript<Long> RESERVE_SCRIPT = new DefaultRedisScript<>("""
            for _, key in ipairs(KEYS) do
              local stock = redis.call('GET', key)
              if (not stock) or tonumber(stock) < 1 then return 0 end
            end
            for _, key in ipairs(KEYS) do redis.call('DECR', key) end
            return 1
            """, Long.class);

    private static final DefaultRedisScript<Long> RESTORE_SCRIPT = new DefaultRedisScript<>("""
            for _, key in ipairs(KEYS) do redis.call('INCR', key) end
            return 1
            """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final boolean enabled;

    public RedisInventoryService(StringRedisTemplate redisTemplate,
                                 @Value("${inventory.redis.enabled:false}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.enabled = enabled;
    }

    public boolean reserve(List<RoomInventory> inventories) {
        if (!enabled) {
            return true;
        }
        inventories.forEach(inventory -> redisTemplate.opsForValue()
                .setIfAbsent(key(inventory), String.valueOf(inventory.getStock())));
        Long result = redisTemplate.execute(RESERVE_SCRIPT, inventories.stream().map(this::key).toList());
        return Long.valueOf(1L).equals(result);
    }

    public void restore(List<RoomInventory> inventories) {
        if (enabled && !inventories.isEmpty()) {
            redisTemplate.execute(RESTORE_SCRIPT, inventories.stream().map(this::key).toList());
        }
    }

    private String key(RoomInventory inventory) {
        return "booking:inventory:" + inventory.getRoomId() + ":" + inventory.getInventoryDate();
    }
}
