package com.fashionshop.shared.application;

/**
 * One write use case, the driving port a controller calls. Each one gets its own interface, e.g. {@code
 * interface CreateProductUseCase extends UseCase<CreateProductCommand, ProductView>}, so a caller depends on
 * exactly the action it uses. Reads are grouped per aggregate in a {@code <Aggregate>QueryUseCase} instead.
 */
@FunctionalInterface
public interface UseCase<I, O> {

    O execute(I input);
}
