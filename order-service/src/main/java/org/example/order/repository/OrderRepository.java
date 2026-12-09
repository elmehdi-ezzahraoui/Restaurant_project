package org.example.order.repository;

import org.example.order.entity.CustomerOrder;
import org.example.order.entity.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @EntityGraph(attributePaths = "items")
    List<CustomerOrder> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "items")
    List<CustomerOrder> findByStatusOrderByIdAsc(OrderStatus status);

    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findWithItemsById(Long id);
}
