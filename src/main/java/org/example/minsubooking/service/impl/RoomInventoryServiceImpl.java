package org.example.minsubooking.service.impl;

import org.example.minsubooking.entity.Order;
import org.example.minsubooking.entity.RoomInventory;
import org.example.minsubooking.mapper.OrderMapper;
import org.example.minsubooking.mapper.RoomInventoryMapper;
import org.example.minsubooking.service.RedisInventoryService;
import org.example.minsubooking.service.RoomInventoryService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RoomInventoryServiceImpl implements RoomInventoryService {

    // Date-slot rows are created lazily. Serializing only this first creation
    // window avoids InnoDB gap-lock deadlocks; stock deduction itself remains
    // fully concurrent through Redis and the versioned SQL update.
    private static final ConcurrentHashMap<String, Object> INVENTORY_INIT_LOCKS = new ConcurrentHashMap<>();

    private final RoomInventoryMapper roomInventoryMapper;
    private final OrderMapper orderMapper;
    private final RedisInventoryService redisInventoryService;

    public RoomInventoryServiceImpl(RoomInventoryMapper roomInventoryMapper,
                                    OrderMapper orderMapper,
                                    RedisInventoryService redisInventoryService) {
        this.roomInventoryMapper = roomInventoryMapper;
        this.orderMapper = orderMapper;
        this.redisInventoryService = redisInventoryService;
    }

    @Override
    public boolean reserve(Order order) {
        String initializationKey = order.getRoomId() + ":" + order.getCheckInDate() + ":" + order.getCheckOutDate();
        Object initializationLock = INVENTORY_INIT_LOCKS.computeIfAbsent(initializationKey, key -> new Object());
        synchronized (initializationLock) {
            List<RoomInventory> inventories = loadOrCreateInventories(order);
            // A concurrent transaction may be creating the same day-slot at
            // this instant. Treat that candidate as unavailable instead of
            // exposing a null inventory row or risking a non-atomic deduction.
            if (inventories.isEmpty()) {
                return false;
            }
            if (!redisInventoryService.reserve(inventories)) {
                return false;
            }

            List<RoomInventory> deducted = new ArrayList<>();
            for (RoomInventory inventory : inventories) {
                if (roomInventoryMapper.deductWithVersion(
                        inventory.getRoomId(), inventory.getInventoryDate(), inventory.getVersion()) != 1) {
                    deducted.forEach(item -> roomInventoryMapper.restoreOne(item.getRoomId(), item.getInventoryDate()));
                    redisInventoryService.restore(inventories);
                    return false;
                }
                deducted.add(inventory);
            }
            return true;
        }
    }

    @Override
    public void release(Order order) {
        List<RoomInventory> inventories = new ArrayList<>();
        for (LocalDate date : bookingDates(order.getCheckInDate(), order.getCheckOutDate())) {
            RoomInventory inventory = roomInventoryMapper.findByRoomAndDate(order.getRoomId(), date);
            if (inventory != null) {
                roomInventoryMapper.restoreOne(order.getRoomId(), date);
                inventories.add(inventory);
            }
        }
        redisInventoryService.restore(inventories);
    }

    @Override
    public List<LocalDate> bookingDates(LocalDate checkInDate, LocalDate checkOutDate) {
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate date = checkInDate; date.isBefore(checkOutDate); date = date.plusDays(1)) {
            dates.add(date);
        }
        return dates;
    }

    private List<RoomInventory> loadOrCreateInventories(Order order) {
        List<RoomInventory> inventories = new ArrayList<>();
        for (LocalDate date : bookingDates(order.getCheckInDate(), order.getCheckOutDate())) {
            RoomInventory inventory = roomInventoryMapper.findByRoomAndDate(order.getRoomId(), date);
            if (inventory == null) {
                // Fallback for dates beyond the pre-created inventory calendar.
                // Existing orders may predate room_inventory, so seed them as occupied.
                int initialStock = orderMapper.countOccupyingOrdersOnDate(order.getRoomId(), date) > 0 ? 0 : 1;
                roomInventoryMapper.insertIfAbsent(order.getRoomId(), date, initialStock);
                inventory = roomInventoryMapper.findByRoomAndDate(order.getRoomId(), date);
            }
            if (inventory == null) {
                return List.of();
            }
            inventories.add(inventory);
        }
        return inventories;
    }
}
