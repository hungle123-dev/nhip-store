package com.fashionshop.catalog.application.service;

import com.fashionshop.catalog.application.dto.ImageFile;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

/** An upload held in memory, as the web layer would hand it over. */
record BytesImageFile(byte[] bytes) implements ImageFile {

    @Override
    public long size() {
        return bytes.length;
    }

    @Override
    public InputStream open() {
        return new ByteArrayInputStream(bytes);
    }
}
