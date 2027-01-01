package com.mdshahriar.outfit;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PhotoController {

    private final ItemRepository items;
    private final PhotoStore photos;

    PhotoController(ItemRepository items, PhotoStore photos) {
        this.items = items;
        this.photos = photos;
    }

    /** Only names found on your own items are ever looked up in the folder. */
    @GetMapping("/photos/{name}")
    ResponseEntity<Resource> photo(@AuthenticationPrincipal Account me, @PathVariable String name) {
        if (items.findAll(me.id()).stream().noneMatch(item -> name.equals(item.photo()))) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(name).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(new FileSystemResource(photos.folder().resolve(name)));
    }
}
