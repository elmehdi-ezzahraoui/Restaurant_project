package org.example.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * "menu-service" est le nom enregistre dans Eureka : Feign resout l'adresse
 * via le load balancer, sans URL en dur.
 */
@FeignClient(name = "menu-service")
public interface MenuServiceClient {

    @GetMapping("/api/v1/menu-items/{id}")
    MenuItemDto getMenuItem(@PathVariable("id") Long id);
}
