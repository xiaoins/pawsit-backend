package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.venue.VenueQuery;
import com.pawsit.dto.venue.VenueRequest;
import com.pawsit.entity.Venue;

public interface VenueService {

    PageResult<Venue> publicPage(VenueQuery query);

    Venue publicDetail(Long id);

    PageResult<Venue> myPage(long page, long size);

    Venue create(VenueRequest request);

    Venue update(Long id, VenueRequest request);

    void delete(Long id);

    PageResult<Venue> adminPage(String keyword, String status, long page, long size);

    void adminUpdateStatus(Long id, String status);
}
