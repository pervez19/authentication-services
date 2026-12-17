package com.mycompany.authenticationservices.mapper;

public interface EntityDtoMapper<I, O> {
    O map(I o);
}
