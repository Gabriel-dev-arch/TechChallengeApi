package com.techchallenge.oficina.shared.web;

import com.techchallenge.oficina.shared.pagination.PageResult;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;

public final class PagedModelFactory {

    private PagedModelFactory() {
    }

    public static <T> PagedModel<T> from(PageResult<T> result, Sort sort) {
        var pageable = PageRequest.of(result.page(), result.size(), sort);
        return new PagedModel<>(new PageImpl<>(result.content(), pageable, result.totalElements()));
    }
}
