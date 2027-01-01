package com.mdshahriar.outfit;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves the photos folder at /photos. */
@Configuration
class PhotoPages implements WebMvcConfigurer {

    private final PhotoStore photos;

    PhotoPages(PhotoStore photos) {
        this.photos = photos;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/photos/**")
                .addResourceLocations(photos.folder().toUri().toString());
    }
}
