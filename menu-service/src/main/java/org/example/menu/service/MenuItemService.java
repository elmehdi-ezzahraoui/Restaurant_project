package org.example.menu.service;

import org.example.menu.dto.MenuItemRequest;
import org.example.menu.dto.MenuItemResponse;
import org.example.menu.entity.MenuItem;
import org.example.menu.exception.MenuItemNotFoundException;
import org.example.menu.repository.MenuItemRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MenuItemService {

    private final MenuItemRepository repository;

    public MenuItemService(MenuItemRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MenuItemResponse findById(Long id) {
        return toResponse(getById(id));
    }

    public MenuItemResponse create(MenuItemRequest request) {
        MenuItem item = new MenuItem(
                request.name(),
                request.description(),
                request.price(),
                request.category(),
                request.available() == null || request.available()
        );
        return toResponse(repository.save(item));
    }

    public MenuItemResponse update(Long id, MenuItemRequest request) {
        MenuItem item = getById(id);
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        item.setCategory(request.category());
        if (request.available() != null) {
            item.setAvailable(request.available());
        }
        return toResponse(repository.save(item));
    }

    public void delete(Long id) {
        repository.delete(getById(id));
    }

    private MenuItem getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new MenuItemNotFoundException(id));
    }

    private MenuItemResponse toResponse(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getPrice(),
                item.getCategory(),
                item.isAvailable()
        );
    }
}
