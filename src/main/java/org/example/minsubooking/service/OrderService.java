package org.example.minsubooking.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.minsubooking.entity.Order;

import java.time.LocalDate;

public interface OrderService extends IService<Order> {

    boolean isRoomAvailable(Long roomId, LocalDate checkInDate, LocalDate checkOutDate);

    boolean createOrder(Order order);

    boolean cancelOrder(Order order);
}
