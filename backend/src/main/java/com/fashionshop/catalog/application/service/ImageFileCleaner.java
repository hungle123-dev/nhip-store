package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.event.ImageRemoved;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Deletes the file of a removed image once the removal has committed (IMG-08). Runs on its own thread; when it
 * fails, the publication stays incomplete in {@code event_publication} and the worker sends it again on restart
 * (ADR-0004). Deleting a key that is already gone succeeds, so running twice is harmless (coding-conventions
 * 112).
 *
 * <p>Not a use case: nobody calls it, so it has no {@code @PreAuthorize}; it runs with no signed-in user.
 */
@Component
class ImageFileCleaner {

    private final ImageStoragePort storage;

    ImageFileCleaner(ImageStoragePort storage) {
        this.storage = storage;
    }

    @ApplicationModuleListener
    void on(ImageRemoved event) {
        storage.delete(event.storageKey());
    }
}
