package com.travel.invoicing.repository;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.Repository;

@NoRepositoryBean
public interface OffsetPagingRepository<T, ID> extends Repository<T, ID> {

    Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    Window<T> findBy(ScrollPosition position, Limit limit, Sort sort);

    default Window<T> findPage(long offset, int limit) {
        ScrollPosition position = offset == 0 ? ScrollPosition.offset() : ScrollPosition.offset(offset - 1);
        return findBy(position, Limit.of(limit), NEWEST_FIRST);
    }
}
