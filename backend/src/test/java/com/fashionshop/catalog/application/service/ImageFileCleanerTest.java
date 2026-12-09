package com.fashionshop.catalog.application.service;

import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;

import com.fashionshop.catalog.application.event.ImageRemoved;
import com.fashionshop.catalog.application.port.driven.ImageStoragePort;
import org.junit.jupiter.api.Test;

class ImageFileCleanerTest {

    private final ImageStoragePort storage = mock(ImageStoragePort.class);
    private final ImageFileCleaner cleaner = new ImageFileCleaner(storage);

    /**
     * The registry may deliver an event twice (after a crash between the delete and marking it done); the
     * second delivery must simply delete again (coding-conventions 112). That a missing key deletes fine is
     * checked against a real S3 API in S3ImageStorageAdapterIT.
     */
    @Test
    void IMG08_deletesTheFileEveryTimeTheEventArrives() {
        var event = new ImageRemoved("products/p/i.png");

        cleaner.on(event);
        cleaner.on(event);

        then(storage).should(times(2)).delete("products/p/i.png");
    }
}
