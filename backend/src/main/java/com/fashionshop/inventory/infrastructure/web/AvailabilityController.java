package com.fashionshop.inventory.infrastructure.web;

import com.fashionshop.inventory.application.port.driving.AvailabilityQueryUseCase;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** The shop's view of stock, open to guests (INV-11). */
@RestController
@Tag(name = "Availability")
class AvailabilityController {

    private final AvailabilityQueryUseCase availability;

    AvailabilityController(AvailabilityQueryUseCase availability) {
        this.availability = availability;
    }

    /**
     * Whether each size of a colourway can be bought now. {@code no-store}: a status cached by the browser or a
     * proxy would keep offering a size that has just sold out (INV-11 asks for a fresh read every time).
     */
    @GetMapping("/api/v1/variants/{code}/availability")
    ResponseEntity<AvailabilityResponse> availability(@PathVariable String code) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(AvailabilityResponse.from(availability.getAvailability(code)));
    }
}
