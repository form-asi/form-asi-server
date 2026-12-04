package com.formasiserver.global.response;

import java.util.List;
import org.jspecify.annotations.Nullable;

public record CursorSliceResponse<T>(List<T> items, boolean hasNext, @Nullable String nextCursor) {
}
