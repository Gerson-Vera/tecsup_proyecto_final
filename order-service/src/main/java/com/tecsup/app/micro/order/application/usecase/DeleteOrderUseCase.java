package com.tecsup.app.micro.order.application.usecase;

import com.tecsup.app.micro.order.domain.exception.OrderNotFoundException;
import com.tecsup.app.micro.order.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Caso de uso: Eliminar una orden
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteOrderUseCase {

    private final OrderRepository orderRepository;

    public void execute(Long id) {
        log.debug("Executing DeleteOrderUseCase for id: {}", id);

        if (!orderRepository.existsById(id)) {
            throw new OrderNotFoundException(id);
        }

        orderRepository.deleteById(id);
        log.info("Order deleted successfully with id: {}", id);
    }
}
