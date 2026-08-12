package com.tecsup.app.micro.order.application.service;

import com.tecsup.app.micro.order.application.usecase.CreateOrderUseCase;
import com.tecsup.app.micro.order.application.usecase.DeleteOrderUseCase;
import com.tecsup.app.micro.order.application.usecase.GetAllOrdersUseCase;
import com.tecsup.app.micro.order.application.usecase.GetOrderByIdUseCase;
import com.tecsup.app.micro.order.application.usecase.GetOrdersByUserUseCase;
import com.tecsup.app.micro.order.application.usecase.UpdateOrderStatusUseCase;
import com.tecsup.app.micro.order.domain.model.Order;
import com.tecsup.app.micro.order.domain.model.OrderItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio de Aplicación de Orden
 * Orquesta los casos de uso y maneja las transacciones
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderApplicationService {

    private final CreateOrderUseCase createOrderUseCase;
    private final GetOrderByIdUseCase getOrderByIdUseCase;
    private final GetAllOrdersUseCase getAllOrdersUseCase;
    private final GetOrdersByUserUseCase getOrdersByUserUseCase;
    private final UpdateOrderStatusUseCase updateOrderStatusUseCase;
    private final DeleteOrderUseCase deleteOrderUseCase;

    @Transactional
    public Order createOrder(Long userId, List<OrderItem> items) {
        return createOrderUseCase.execute(userId, items);
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long id) {
        return getOrderByIdUseCase.execute(id);
    }

    @Transactional(readOnly = true)
    public List<Order> getAllOrders() {
        return getAllOrdersUseCase.execute();
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByUser(Long userId) {
        return getOrdersByUserUseCase.execute(userId);
    }

    @Transactional
    public Order updateOrderStatus(Long id, String status) {
        return updateOrderStatusUseCase.execute(id, status);
    }

    @Transactional
    public void deleteOrder(Long id) {
        deleteOrderUseCase.execute(id);
    }
}
