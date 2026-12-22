package com.mycompany.authenticationservices.mapper;

import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class ListResultBuilder {

    public <I, O> List<O> build(List<I> list, EntityDtoMapper<I, O> mapper) {
        return list.stream().map(mapper::map).toList();
    }
}
