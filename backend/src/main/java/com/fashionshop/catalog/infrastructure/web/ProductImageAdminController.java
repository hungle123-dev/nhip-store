package com.fashionshop.catalog.infrastructure.web;

import com.fashionshop.catalog.application.dto.AddImageCommand;
import com.fashionshop.catalog.application.dto.ImageFileInput;
import com.fashionshop.catalog.application.dto.RemoveImageCommand;
import com.fashionshop.catalog.application.dto.ReorderImagesCommand;
import com.fashionshop.catalog.application.port.driving.AddImageUseCase;
import com.fashionshop.catalog.application.port.driving.RemoveImageUseCase;
import com.fashionshop.catalog.application.port.driving.ReorderImagesUseCase;
import com.fashionshop.shared.web.ETags;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Photos of a colourway (BR-63, ADR-0012). Like every product edit, each change needs {@code If-Match} and
 * moves the product's version (IMG-10). A file over 5 MB never gets here: the multipart limit answers 413
 * while it is still arriving (IMG-02).
 */
@RestController
@Tag(name = "Admin products")
@RequestMapping("/api/v1/admin/products/{id}/variants/{code}/images")
class ProductImageAdminController {

    private final AddImageUseCase addImage;
    private final ReorderImagesUseCase reorderImages;
    private final RemoveImageUseCase removeImage;

    ProductImageAdminController(
            AddImageUseCase addImage, ReorderImagesUseCase reorderImages, RemoveImageUseCase removeImage) {
        this.addImage = addImage;
        this.reorderImages = reorderImages;
        this.removeImage = removeImage;
    }

    /** IMG-01: the file goes last in the colourway's list. A blank {@code alt} becomes "product – colour". */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SuppressWarnings("checkstyle:ParameterNumber")
    ResponseEntity<ProductResponse> add(
            @PathVariable UUID id,
            @PathVariable String code,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "alt", required = false) @Nullable @Size(max = ApiFormats.ALT_MAX) String alt) {
        var command = new AddImageCommand(id, ETags.requireVersion(ifMatch), code, alt, new UploadedFile(file));
        var view = addImage.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .eTag(ETags.of(view.version()))
                .body(ProductResponse.from(view));
    }

    /**
     * IMG-06, IMG-07: the whole new order, so sending it twice ends in the same state (PUT).
     * The current order again is not a change and keeps the ETag.
     */
    @PutMapping("/order")
    ResponseEntity<ProductResponse> reorder(
            @PathVariable UUID id,
            @PathVariable String code,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
            @Valid @RequestBody ReorderImagesRequest request) {
        var command = new ReorderImagesCommand(id, ETags.requireVersion(ifMatch), code, request.imageIds());
        var view = reorderImages.execute(command);
        return ResponseEntity.ok().eTag(ETags.of(view.version())).body(ProductResponse.from(view));
    }

    /**
     * IMG-08: 204 with the new ETag, like removing a size. The file itself is deleted shortly after, once the
     * change is committed.
     */
    @DeleteMapping("/{imageId}")
    ResponseEntity<Void> remove(
            @PathVariable UUID id,
            @PathVariable String code,
            @PathVariable UUID imageId,
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
        var command = new RemoveImageCommand(id, ETags.requireVersion(ifMatch), code, imageId);
        var view = removeImage.execute(command);
        return ResponseEntity.noContent().eTag(ETags.of(view.version())).build();
    }

    /** The multipart file as the use case sees it; its name and {@code Content-Type} are left out on purpose. */
    private record UploadedFile(MultipartFile file) implements ImageFileInput {

        @Override
        public long size() {
            return file.getSize();
        }

        @Override
        public InputStream open() throws IOException {
            return file.getInputStream();
        }
    }
}
