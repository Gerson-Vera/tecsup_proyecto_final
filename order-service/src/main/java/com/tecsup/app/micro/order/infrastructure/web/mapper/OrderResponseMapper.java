package com.tecsup.app.micro.order.infrastructure.web.mapper;

import com.tecsup.app.micro.order.domain.model.Order;
import com.tecsup.app.micro.order.domain.model.OrderItem;
import com.tecsup.app.micro.order.infrastructure.client.ProductClient;
import com.tecsup.app.micro.order.infrastructure.client.dto.ProductDTO;
import com.tecsup.app.micro.order.infrastructure.web.dto.OrderItemResponse;
import com.tecsup.app.micro.order.infrastructure.web.dto.OrderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Construye el OrderResponse enriqueciendo cada item con la información
 * actual del producto (nombre, precio) obtenida del Product Service.
 * No se implementa con MapStruct porque requiere una llamada HTTP externa.
 */
@Component
@RequiredArgsConstructor
public class OrderResponseMapper {

    private final ProductClient productClient;

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(this::toItemResponse)
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .items(items)
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    public List<OrderResponse> toResponseList(List<Order> orders) {
        return orders.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        ProductDTO product = productClient.getProductById(item.getProductId());

        OrderItemResponse.ProductInfo productInfo = OrderItemResponse.ProductInfo.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .build();

        return OrderItemResponse.builder()
                .id(item.getId())
                .product(productInfo)
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }
}
