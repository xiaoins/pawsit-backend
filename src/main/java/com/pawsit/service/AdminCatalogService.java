package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.admin.AdminServiceRequest;
import com.pawsit.dto.admin.AdminVenueRequest;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.Venue;

public interface AdminCatalogService {

    Venue createVenue(AdminVenueRequest request);

    Venue updateVenue(Long id, AdminVenueRequest request);

    void deleteVenue(Long id);

    PageResult<ServiceItem> services(String type, Long providerId, String status, long page, long size);

    ServiceItem createService(AdminServiceRequest request);

    ServiceItem updateService(Long id, AdminServiceRequest request);

    void deleteService(Long id);
}
