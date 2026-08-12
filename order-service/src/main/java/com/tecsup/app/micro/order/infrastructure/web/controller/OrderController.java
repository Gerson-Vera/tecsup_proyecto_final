package com.tecsup.app.micro.order.infrastructure.web.controller;

import com.tecsup.app.micro.order.application.service.OrderApplicationService;
import com.tecsup.app.micro.order.domain.model.Order;
import com.tecsup.app.micro.order.domain.model.OrderItem;
import com.tecsup.app.micro.order.infrastructure.web.dto.CreateOrderRequest;
import com.tecsup.app.micro.order.infrastructure.web.dto.OrderItemRequest;
import com.tecsup.app.micro.order.infrastructure.web.dto.OrderResponse;
import com.tecsup.app.micro.order.infrastructure.web.dto.UpdateOrderStatusRequest;
import com.tecsup.app.micro.order.infrastructure.web.mapper.OrderResponseMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Controlador REST de Órdenes
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final OrderApplicationService orderApplicationService;
    private final OrderResponseMapper orderResponseMapper;

    /**
     * Obtiene todas las órdenes
     */
    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        log.info("REST request to get all orders");
        List<Order> orders = orderApplicationService.getAllOrders();
        return ResponseEntity.ok(orderResponseMapper.toResponseList(orders));
    }

    /**
     * Obtiene una orden por ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        log.info("REST request to get order by id: {}", id);
        Order order = orderApplicationService.getOrderById(id);
        return ResponseEntity.ok(orderResponseMapper.toResponse(order));
    }

    /**
     * Obtiene las órdenes de un usuario
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderResponse>> getOrdersByUser(@PathVariable Long userId) {
        log.info("REST request to get orders by user: {}", userId);
        List<Order> orders = orderApplicationService.getOrdersByUser(userId);
        return ResponseEntity.ok(orderResponseMapper.toResponseList(orders));
    }

    /**
     * Crea una nueva orden de compra.
     * Valida el usuario en el User Service y cada producto en el Product Service.
     */
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("REST request to create order for userId: {}", request.getUserId());

        List<OrderItem> items = request.getItems().stream()
                .map(this::toOrderItem)
                .collect(Collectors.toList());

        Order createdOrder = orderApplicationService.createOrder(request.getUserId(), items);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderResponseMapper.toResponse(createdOrder));
    }

    /**
     * Actualiza el estado de una orden
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        log.info("REST request to update status of order id: {} to {}", id, request.getStatus());
        Order updatedOrder = orderApplicationService.updateOrderStatus(id, request.getStatus());
        return ResponseEntity.ok(orderResponseMapper.toResponse(updatedOrder));
    }

    /**
     * Elimina una orden
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        log.info("REST request to delete order with id: {}", id);
        orderApplicationService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Endpoint de salud
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Order Service running with Clean Architecture!");
    }

    private OrderItem toOrderItem(OrderItemRequest request) {
        return OrderItem.builder()
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .build();
    }
}
