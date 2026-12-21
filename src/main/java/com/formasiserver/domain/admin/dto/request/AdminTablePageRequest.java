package com.formasiserver.domain.admin.dto.request;

import com.formasiserver.global.exception.ApiException;
import com.formasiserver.global.exception.ErrorCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public record AdminTablePageRequest(int page, int size, boolean all) {

    public Pageable toPageable() {
        if (all) {
            return Pageable.unpaged();
        }
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        return PageRequest.of(page, size);
    }
}
