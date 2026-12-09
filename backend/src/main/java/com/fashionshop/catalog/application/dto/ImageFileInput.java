package com.fashionshop.catalog.application.dto;

import java.io.IOException;
import java.io.InputStream;

/**
 * An uploaded file as the use case sees it: no HTTP type leaks in. The web layer has already refused files
 * over the size limit (IMG-02), so {@link #size()} is known and bounded.
 */
public interface ImageFileInput {

    long size();

    /** A fresh stream from the first byte each time; the caller closes it. */
    InputStream open() throws IOException;
}
