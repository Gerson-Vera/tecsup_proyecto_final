package com.tecsup.app.micro.order.application.usecase;

import com.tecsup.app.micro.order.domain.exception.InvalidOrderDataException;
import com.tecsup.app.micro.order.domain.model.Order;
import com.tecsup.app.micro.order.domain.model.OrderItem;
import com.tecsup.app.micro.order.domain.repository.OrderRepository;
import com.tecsup.app.micro.order.infrastructure.client.ProductClient;
import com.tecsup.app.micro.order.infrastructure.client.UserClient;
import com.tecsup.app.micro.order.infrastructure.client.dto.ProductDTO;
import com.tecsup.app.micro.order.infrastructure.client.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Caso de uso: Crear una nueva orden de compra
 * Valida el usuario (User Service) y cada producto (Product Service),
 * calcula subtotales y el total, y genera el número de orden.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public Order execute(Long userId, List<OrderItem> requestedItems) {
        log.debug("Executing CreateOrderUseCase for userId: {}", userId);

        if (userId == null || requestedItems == null || requestedItems.isEmpty()) {
            throw new InvalidOrderDataException("userId and at least one item are required");
        }

        // Validar que el usuario existe en el User Service
        UserDTO user = userClient.getUserById(userId);
        log.info("User validated for order: {}", user.getName());

        // Validar cada producto en el Product Service y calcular su subtotal
        List<OrderItem> items = requestedItems.stream()
                .map(this::resolveItem)
                .collect(Collectors.toList());

        Order order = Order.builder()
                .orderNumber("PENDING")
                .userId(userId)
                .status(Order.PENDING)
                .items(items)
                .build();
        order.calculateTotalAmount();

        if (!order.isValid()) {
            throw new InvalidOrderDataException("Invalid order data. userId and valid items are required.");
        }

        // Primer guardado: obtiene el id generado por la base de datos
        Order savedOrder = orderRepository.save(order);

        // Genera el número de orden final usando el id generado y lo persiste
        savedOrder.setOrderNumber(generateOrderNumber(savedOrder.getId()));
        savedOrder = orderRepository.save(savedOrder);

        log.info("Order created successfully with id: {} and number: {}",
                savedOrder.getId(), savedOrder.getOrderNumber());

        return savedOrder;
    }

    private OrderItem resolveItem(OrderItem requestedItem) {
        if (requestedItem.getProductId() == null
                || requestedItem.getQuantity() == null
                || requestedItem.getQuantity() <= 0) {
            throw new InvalidOrderDataException("Each item requires a productId and a quantity greater than zero");
        }

        ProductDTO product = productClient.getProductById(requestedItem.getProductId());
        log.info("Product validated for order: {}", product.getName());

        OrderItem item = OrderItem.builder()
                .productId(product.getId())
                .quantity(requestedItem.getQuantity())
                .unitPrice(product.getPrice())
                .build();
        item.calculateSubtotal();

        return item;
    }

    private String generateOrderNumber(Long id) {
        int year = Year.now().getValue();
        return String.format("ORD-%d-%03d", year, id);
    }
}
