package org.example.order.service;

import feign.FeignException;
import org.example.order.client.MenuItemDto;
import org.example.order.client.MenuServiceClient;
import org.example.order.dto.OrderItemRequest;
import org.example.order.dto.OrderItemResponse;
import org.example.order.dto.OrderRequest;
import org.example.order.dto.OrderResponse;
import org.example.order.entity.CustomerOrder;
import org.example.order.entity.OrderItem;
import org.example.order.entity.OrderStatus;
import org.example.order.exception.InvalidOrderException;
import org.example.order.exception.MenuServiceUnavailableException;
import org.example.order.exception.OrderNotFoundException;
import org.example.order.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class OrderService {

    private final OrderRepository repository;
    private final MenuServiceClient menuClient;

    public OrderService(OrderRepository repository, MenuServiceClient menuClient) {
        this.repository = repository;
        this.menuClient = menuClient;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll(OrderStatus status) {
        List<CustomerOrder> orders = status == null
                ? repository.findAllByOrderByIdAsc()
                : repository.findByStatusOrderByIdAsc(status);
        return orders.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return toResponse(getById(id));
    }

    public OrderResponse create(OrderRequest request) {
        CustomerOrder order = new CustomerOrder(request.customerName());
        fillItems(order, request.items());
        return toResponse(repository.saveAndFlush(order));
    }

    public OrderResponse update(Long id, OrderRequest request) {
        CustomerOrder order = getById(id);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderException("Only PENDING orders can be modified (current status: "
                    + order.getStatus() + ")");
        }
        order.setCustomerName(request.customerName());
        order.clearItems();
        fillItems(order, request.items());
        return toResponse(repository.saveAndFlush(order));
    }

    public OrderResponse updateStatus(Long id, OrderStatus target) {
        CustomerOrder order = getById(id);
        if (!order.getStatus().canMoveTo(target)) {
            throw new InvalidOrderException("Transition " + order.getStatus() + " -> " + target + " is not allowed");
        }
        order.setStatus(target);
        return toResponse(repository.saveAndFlush(order));
    }

    public void delete(Long id) {
        repository.delete(getById(id));
    }

    private void fillItems(CustomerOrder order, List<OrderItemRequest> items) {
        for (OrderItemRequest itemRequest : items) {
            MenuItemDto menuItem = fetchMenuItem(itemRequest.menuItemId());
            if (!menuItem.available()) {
                throw new InvalidOrderException("Menu item " + menuItem.id() + " (" + menuItem.name()
                        + ") is not available");
            }
            order.addItem(new OrderItem(menuItem.id(), menuItem.name(), menuItem.price(), itemRequest.quantity()));
        }
        order.recalculateTotal();
    }

    private MenuItemDto fetchMenuItem(Long menuItemId) {
        try {
            return menuClient.getMenuItem(menuItemId);
        } catch (FeignException.NotFound exception) {
            throw new InvalidOrderException("Menu item " + menuItemId + " does not exist");
        } catch (FeignException exception) {
            throw new MenuServiceUnavailableException(exception);
        }
    }

    private CustomerOrder getById(Long id) {
        return repository.findWithItemsById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    private OrderResponse toResponse(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getMenuItemId(),
                        item.getMenuItemName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerName(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                items
        );
    }
}