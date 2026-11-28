package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.admin.AdminProviderQuery;
import com.pawsit.dto.admin.AdminProviderVO;
import com.pawsit.dto.admin.AuditRequest;
import com.pawsit.dto.provider.ProviderProfileRequest;
import com.pawsit.dto.provider.ProviderProfileVO;
import com.pawsit.dto.provider.ProviderStatsVO;
import com.pawsit.dto.provider.ProviderVO;
import com.pawsit.entity.ProviderProfile;

public interface ProviderService {

    ProviderProfileVO myProfile();

    ProviderProfileVO saveMyProfile(ProviderProfileRequest request);

    PageResult<ProviderVO> publicPage(String keyword, long page, long size);

    ProviderVO publicDetail(Long userId);

    ProviderStatsVO myStats();

    PageResult<AdminProviderVO> adminPage(AdminProviderQuery query);

    void audit(Long userId, AuditRequest request);

    ProviderProfile requireApproved(Long userId);
}
