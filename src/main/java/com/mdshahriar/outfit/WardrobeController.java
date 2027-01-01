package com.mdshahriar.outfit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    List<Item> all(@AuthenticationPrincipal Account me) {
        return items.findAll(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Item add(@AuthenticationPrincipal Account me, @ModelAttribute ItemDetails details,
             @RequestParam(required = false) MultipartFile photo) {
        details.check();
        return items.find(me.id(), items.add(me.id(), details, photos.save(photo)));
    }

    @PutMapping("/{id}")
    Item edit(@AuthenticationPrincipal Account me, @PathVariable long id, @ModelAttribute ItemDetails details,
              @RequestParam(required = false) MultipartFile photo) {
        details.check();
        String oldPhoto = items.find(me.id(), id).photo();
        String newPhoto = photos.save(photo);
        items.update(me.id(), id, details, newPhoto == null ? oldPhoto : newPhoto);
        if (newPhoto != null) photos.delete(oldPhoto);
        return items.find(me.id(), id);
    }

    @PutMapping("/{id}/wash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void wash(@AuthenticationPrincipal Account me, @PathVariable long id, @RequestBody Wash wash) {
        items.setInWash(me.id(), id, wash.inWash());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Account me, @PathVariable long id) {
        String photo = items.find(me.id(), id).photo();
        items.delete(me.id(), id);
        photos.delete(photo);
    }
}
