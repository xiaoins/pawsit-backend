package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.admin.AdminBookingQuery;
import com.pawsit.dto.admin.AdminUserCreateRequest;
import com.pawsit.dto.admin.AdminUserQuery;
import com.pawsit.dto.admin.AdminUserUpdateRequest;
import com.pawsit.dto.admin.AdminUserVO;
import com.pawsit.dto.admin.StatisticsVO;

public interface AdminService {

    PageResult<AdminUserVO> users(AdminUserQuery query);

    void updateUserStatus(Long userId, Integer status);

    AdminUserVO createUser(AdminUserCreateRequest request);

    AdminUserVO updateUser(Long userId, AdminUserUpdateRequest request);

    void deleteUser(Long userId);

    StatisticsVO statistics();

    byte[] exportBookings(AdminBookingQuery query);
}
