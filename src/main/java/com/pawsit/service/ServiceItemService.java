package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.service.ServiceItemRequest;
import com.pawsit.dto.service.ServiceQuery;
import com.pawsit.entity.ServiceItem;

public interface ServiceItemService {

    PageResult<ServiceItem> publicPage(ServiceQuery query);

    ServiceItem publicDetail(Long id);

    PageResult<ServiceItem> myPage(String type, long page, long size);

    ServiceItem create(ServiceItemRequest request);

    ServiceItem update(Long id, ServiceItemRequest request);

    void delete(Long id);
}
