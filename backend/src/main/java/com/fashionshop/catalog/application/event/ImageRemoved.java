package com.fashionshop.catalog.application.event;

/**
 * An image left its colourway (IMG-08) and its file is no longer needed. Internal to the catalog: other
 * modules have no use for it, so it is not part of a public {@code events} package.
 *
 * <p>Published inside the removing transaction, so Spring Modulith stores it in {@code event_publication}
 * together with the change (ADR-0004). A rollback drops both; after a commit the file is deleted by a listener,
 * and a deletion that fails stays recorded until the worker sends the event again.
 *
 * @param storageKey where the file is in object storage
 */
public record ImageRemoved(String storageKey) {}
