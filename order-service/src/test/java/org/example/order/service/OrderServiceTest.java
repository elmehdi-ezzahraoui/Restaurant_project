package org.example.order.service;

import feign.FeignException;
import feign.Request;
import org.example.order.client.MenuItemDto;
import org.example.order.client.MenuServiceClient;
import org.example.order.dto.OrderItemRequest;
import org.example.order.dto.OrderRequest;
import org.example.order.dto.OrderResponse;
import org.example.order.entity.CustomerOrder;
import org.example.order.entity.OrderStatus;
import org.example.order.exception.InvalidOrderException;
import org.example.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private OrderRepository repository;
    private MenuServiceClient menuClient;
    private OrderService service;

    @BeforeEach
    void setUp() {
        repository = mock(OrderRepository.class);
        menuClient = mock(MenuServiceClient.class);
        service = new OrderService(repository, menuClient);
        when(repository.saveAndFlush(any(CustomerOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createComputesLineTotalsAndOrderTotal() {
        when(menuClient.getMenuItem(1L)).thenReturn(menuItem(1L, "Tajine", "45.50", true));
        when(menuClient.getMenuItem(2L)).thenReturn(menuItem(2L, "The", "10.00", true));

        OrderResponse response = service.create(new OrderRequest("Hanae", List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(2L, 3))));

        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(0).unitPrice()).isEqualByComparingTo("45.50");
        assertThat(response.items().get(0).lineTotal()).isEqualByComparingTo("91.00");
        assertThat(response.totalAmount()).isEqualByComparingTo("121.00");
    }

    @Test
    void createRejectsUnavailableMenuItem() {
        when(menuClient.getMenuItem(1L)).thenReturn(menuItem(1L, "Tajine", "45.50", false));

        assertThatThrownBy(() -> service.create(new OrderRequest("Hanae", List.of(new OrderItemRequest(1L, 1)))))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void createRejectsUnknownMenuItem() {
        Request request = Request.create(Request.HttpMethod.GET, "/api/v1/menu-items/99", Map.of(), null,
                StandardCharsets.UTF_8, null);
        when(menuClient.getMenuItem(99L)).thenThrow(
                new FeignException.NotFound("not found", request, null, Map.of()));

        assertThatThrownBy(() -> service.create(new OrderRequest("Hanae", List.of(new OrderItemRequest(99L, 1)))))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("does not exist");
    }

    @Test
    void statusFollowsAllowedTransitionsOnly() {
        CustomerOrder order = new CustomerOrder("Hanae");
        when(repository.findWithItemsById(1L)).thenReturn(Optional.of(order));

        assertThat(service.updateStatus(1L, OrderStatus.CONFIRMED).status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThatThrownBy(() -> service.updateStatus(1L, OrderStatus.DELIVERED))
                .isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void updateIsRefusedWhenOrderIsNotPending() {
        CustomerOrder order = new CustomerOrder("Hanae");
        order.setStatus(OrderStatus.CONFIRMED);
        when(repository.findWithItemsById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.update(1L, new OrderRequest("Hanae", List.of(new OrderItemRequest(1L, 1)))))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("PENDING");
    }

    private static MenuItemDto menuItem(Long id, String name, String price, boolean available) {
        return new MenuItemDto(id, name, null, new BigDecimal(price), "Plat", available);
    }
}
