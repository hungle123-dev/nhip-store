package com.fashionshop.shared.persistence;

import com.fashionshop.shared.domain.Money;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.jspecify.annotations.Nullable;

/** Stores {@link Money} as a {@code bigint} number of đồng. Applied to every {@code Money} attribute. */
@Converter(autoApply = true)
public class MoneyConverter implements AttributeConverter<Money, Long> {

    @Override
    public @Nullable Long convertToDatabaseColumn(@Nullable Money money) {
        return money == null ? null : money.amount();
    }

    @Override
    public @Nullable Money convertToEntityAttribute(@Nullable Long amount) {
        return amount == null ? null : Money.of(amount);
    }
}
