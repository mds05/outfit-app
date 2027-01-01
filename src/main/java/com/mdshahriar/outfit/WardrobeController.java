package com.mdshahriar.outfit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/items")
class WardrobeController {

    record Wash(boolean inWash) {}

    private final ItemRepository items;
    private final PhotoStore photos;

    WardrobeController(ItemRepository items, PhotoStore photos) {
        this.items = items;
        this.photos = photos;
    }

    @GetMapping
    List<Item> all() {
        return items.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Item add(@ModelAttribute ItemDetails details, @RequestParam(required = false) MultipartFile photo) {
        details.check();
        return items.find(items.add(details, photos.save(photo)));
    }

    @PutMapping("/{id}")
    Item edit(@PathVariable long id, @ModelAttribute ItemDetails details,
              @RequestParam(required = false) MultipartFile photo) {
        details.check();
        String oldPhoto = items.find(id).photo();
        String newPhoto = photos.save(photo);
        items.update(id, details, newPhoto == null ? oldPhoto : newPhoto);
        if (newPhoto != null) photos.delete(oldPhoto);
        return items.find(id);
    }

    @PutMapping("/{id}/wash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void wash(@PathVariable long id, @RequestBody Wash wash) {
        items.setInWash(id, wash.inWash());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        String photo = items.find(id).photo();
        items.delete(id);
        photos.delete(photo);
    }
}
