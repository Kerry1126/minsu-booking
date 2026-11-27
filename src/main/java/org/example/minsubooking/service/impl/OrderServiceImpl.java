package org.example.minsubooking.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.minsubooking.entity.Order;
import org.example.minsubooking.entity.Room;
import org.example.minsubooking.mapper.OrderMapper;
import org.example.minsubooking.mapper.RoomMapper;
import org.example.minsubooking.service.OrderService;
import org.example.minsubooking.service.RoomInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order>
        implements OrderService {

    private static final List<String> OCCUPYING_STATUSES = List.of("PENDING", "PAID", "CONFIRMED", "COMPLETED");

    private final RoomMapper roomMapper;
    private final RoomInventoryService roomInventoryService;

    public OrderServiceImpl(RoomMapper roomMapper, RoomInventoryService roomInventoryService) {
        this.roomMapper = roomMapper;
        this.roomInventoryService = roomInventoryService;
    }

    @Override
    @Transactional
    public boolean createOrder(Order order) {
        // Do not lock the whole room: independent dates can be booked in parallel.
        // The per-day inventory rows use optimistic compare-and-swap below.
        Room room = roomMapper.selectById(order.getRoomId());
        if (room == null || !Integer.valueOf(1).equals(room.getStatus())) {
            return false;
        }
        if (!roomInventoryService.reserve(order)) {
            return false;
        }
        boolean saved = save(order);
        if (!saved) {
            roomInventoryService.release(order);
        }
        return saved;
    }

    @Override
    public boolean isRoomAvailable(Long roomId, LocalDate checkInDate, LocalDate checkOutDate) {
        if (roomId == null || checkInDate == null || checkOutDate == null) {
            return true;
        }

        return !lambdaQuery()
                .eq(Order::getRoomId, roomId)
                .in(Order::getStatus, OCCUPYING_STATUSES)
                .lt(Order::getCheckInDate, checkOutDate)
                .gt(Order::getCheckOutDate, checkInDate)
                .exists();
    }

    @Override
    @Transactional
    public boolean cancelOrder(Order order) {
        if (!"PENDING".equals(order.getStatus()) && !"CONFIRMED".equals(order.getStatus())) {
            return false;
        }
        order.setStatus("CANCELLED");
        if (!updateById(order)) {
            return false;
        }
        roomInventoryService.release(order);
        return true;
    }
}
