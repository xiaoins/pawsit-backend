package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.common.enums.AuditStatus;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.dto.admin.AdminProviderQuery;
import com.pawsit.dto.admin.AdminProviderVO;
import com.pawsit.dto.admin.AuditRequest;
import com.pawsit.dto.provider.ProviderProfileRequest;
import com.pawsit.dto.provider.ProviderProfileVO;
import com.pawsit.dto.provider.ProviderStatsVO;
import com.pawsit.dto.provider.ProviderVO;
import com.pawsit.entity.Booking;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.SysUser;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.service.ProviderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProviderServiceImpl implements ProviderService {

    private final ProviderProfileMapper providerProfileMapper;
    private final SysUserMapper sysUserMapper;
    private final BookingMapper bookingMapper;

    @Override
    public ProviderProfileVO myProfile() {
        ProviderProfile profile = findByUserId(UserContext.userId());
        if (profile == null) {
            throw new BusinessException("服务人员资料不存在");
        }
        return toProfileVO(profile);
    }

    @Override
    public ProviderProfileVO saveMyProfile(ProviderProfileRequest request) {
        ProviderProfile profile = findByUserId(UserContext.userId());
        if (profile == null) {
            throw new BusinessException("服务人员资料不存在");
        }
        profile.setRealName(request.getRealName());
        profile.setIdCard(request.getIdCard());
        profile.setExperienceYears(request.getExperienceYears() == null ? 0 : request.getExperienceYears());
        profile.setIntro(request.getIntro());
        profile.setCertifications(request.getCertifications());
        profile.setServiceArea(request.getServiceArea());
        if (AuditStatus.REJECTED.name().equals(profile.getAuditStatus())) {
            profile.setAuditStatus(AuditStatus.PENDING.name());
            profile.setAuditRemark(null);
        }
        providerProfileMapper.updateById(profile);
        return toProfileVO(profile);
    }

    @Override
    public PageResult<ProviderVO> publicPage(String keyword, long page, long size) {
        LambdaQueryWrapper<ProviderProfile> wrapper = new LambdaQueryWrapper<ProviderProfile>()
                .eq(ProviderProfile::getAuditStatus, AuditStatus.APPROVED.name())
                .orderByDesc(ProviderProfile::getRatingAvg)
                .orderByDesc(ProviderProfile::getOrderCount);
        if (StringUtils.hasText(keyword)) {
            String k = keyword.trim();
            wrapper.and(w -> w.like(ProviderProfile::getRealName, k)
                    .or().like(ProviderProfile::getServiceArea, k)
                    .or().like(ProviderProfile::getIntro, k));
        }
        Page<ProviderProfile> profilePage = providerProfileMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Long, SysUser> users = loadUsers(profilePage.getRecords().stream()
                .map(ProviderProfile::getUserId).toList());
        List<ProviderVO> records = profilePage.getRecords().stream()
                .map(p -> toProviderVO(p, users.get(p.getUserId())))
                .toList();
        return PageResult.of(records, profilePage.getTotal(), profilePage.getCurrent(), profilePage.getSize());
    }

    @Override
    public ProviderVO publicDetail(Long userId) {
        ProviderProfile profile = findByUserId(userId);
        if (profile == null || !AuditStatus.APPROVED.name().equals(profile.getAuditStatus())) {
            throw new BusinessException(404, "服务人员不存在或未通过审核");
        }
        return toProviderVO(profile, sysUserMapper.selectById(userId));
    }

    @Override
    public ProviderStatsVO myStats() {
        ProviderProfile profile = findByUserId(UserContext.userId());
        if (profile == null) {
            throw new BusinessException("服务人员资料不存在");
        }
        Long providerId = UserContext.userId();
        ProviderStatsVO vo = new ProviderStatsVO();
        vo.setPendingAcceptCount(count(providerId, BookingStatus.PENDING_ACCEPT));
        vo.setAcceptedCount(count(providerId, BookingStatus.ACCEPTED));
        vo.setInServiceCount(count(providerId, BookingStatus.IN_SERVICE));
        vo.setCompletedOrderCount(profile.getOrderCount() == null ? 0 : profile.getOrderCount());
        BigDecimal income = bookingMapper.sumProviderIncome(providerId);
        vo.setIncome(income == null ? BigDecimal.ZERO : income);
        vo.setRatingAvg(profile.getRatingAvg());
        vo.setRatingCount(profile.getRatingCount() == null ? 0 : profile.getRatingCount());
        vo.setAuditStatus(profile.getAuditStatus());
        return vo;
    }

    @Override
    public PageResult<AdminProviderVO> adminPage(AdminProviderQuery query) {
        LambdaQueryWrapper<ProviderProfile> wrapper = new LambdaQueryWrapper<ProviderProfile>()
                .orderByDesc(ProviderProfile::getId);
        if (StringUtils.hasText(query.getAuditStatus())) {
            wrapper.eq(ProviderProfile::getAuditStatus, query.getAuditStatus().trim());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String k = query.getKeyword().trim();
            List<Long> userIds = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                            .select(SysUser::getId)
                            .like(SysUser::getEmail, k).or().like(SysUser::getPhone, k).or().like(SysUser::getNickname, k))
                    .stream().map(SysUser::getId).toList();
            wrapper.and(w -> {
                w.like(ProviderProfile::getRealName, k)
                        .or().like(ProviderProfile::getServiceArea, k)
                        .or().like(ProviderProfile::getIdCard, k);
                if (!userIds.isEmpty()) {
                    w.or().in(ProviderProfile::getUserId, userIds);
                }
            });
        }
        Page<ProviderProfile> page = providerProfileMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, SysUser> users = loadUsers(page.getRecords().stream()
                .map(ProviderProfile::getUserId).toList());
        List<AdminProviderVO> records = page.getRecords().stream()
                .map(p -> toAdminVO(p, users.get(p.getUserId())))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void audit(Long userId, AuditRequest request) {
        ProviderProfile profile = findByUserId(userId);
        if (profile == null) {
            throw new BusinessException(404, "服务人员资料不存在");
        }
        boolean approve = "APPROVE".equals(request.getAction());
        profile.setAuditStatus(approve ? AuditStatus.APPROVED.name() : AuditStatus.REJECTED.name());
        profile.setAuditRemark(request.getRemark());
        providerProfileMapper.updateById(profile);
    }

    @Override
    public ProviderProfile requireApproved(Long userId) {
        ProviderProfile profile = findByUserId(userId);
        if (profile == null) {
            throw new BusinessException("请先完善服务人员资料");
        }
        if (!AuditStatus.APPROVED.name().equals(profile.getAuditStatus())) {
            throw new BusinessException("服务人员资料尚未通过审核，暂不能发布服务");
        }
        return profile;
    }

    private long count(Long providerId, BookingStatus status) {
        return bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getProviderId, providerId)
                .eq(Booking::getStatus, status.name()));
    }

    private ProviderProfile findByUserId(Long userId) {
        return providerProfileMapper.selectOne(new LambdaQueryWrapper<ProviderProfile>()
                .eq(ProviderProfile::getUserId, userId));
    }

    private Map<Long, SysUser> loadUsers(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private ProviderProfileVO toProfileVO(ProviderProfile p) {
        ProviderProfileVO vo = new ProviderProfileVO();
        vo.setUserId(p.getUserId());
        vo.setRealName(p.getRealName());
        vo.setIdCard(p.getIdCard());
        vo.setExperienceYears(p.getExperienceYears());
        vo.setIntro(p.getIntro());
        vo.setCertifications(p.getCertifications());
        vo.setServiceArea(p.getServiceArea());
        vo.setAuditStatus(p.getAuditStatus());
        vo.setAuditRemark(p.getAuditRemark());
        vo.setRatingAvg(p.getRatingAvg());
        vo.setRatingCount(p.getRatingCount());
        vo.setOrderCount(p.getOrderCount());
        return vo;
    }

    private ProviderVO toProviderVO(ProviderProfile p, SysUser user) {
        ProviderVO vo = new ProviderVO();
        vo.setUserId(p.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        vo.setRealName(p.getRealName());
        vo.setExperienceYears(p.getExperienceYears());
        vo.setIntro(p.getIntro());
        vo.setServiceArea(p.getServiceArea());
        vo.setCertifications(p.getCertifications());
        vo.setRatingAvg(p.getRatingAvg());
        vo.setRatingCount(p.getRatingCount());
        vo.setOrderCount(p.getOrderCount());
        return vo;
    }

    private AdminProviderVO toAdminVO(ProviderProfile p, SysUser user) {
        AdminProviderVO vo = new AdminProviderVO();
        vo.setUserId(p.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setEmail(user.getEmail());
            vo.setPhone(user.getPhone());
            vo.setAvatar(user.getAvatar());
        }
        vo.setRealName(p.getRealName());
        vo.setIdCard(p.getIdCard());
        vo.setExperienceYears(p.getExperienceYears());
        vo.setIntro(p.getIntro());
        vo.setCertifications(p.getCertifications());
        vo.setServiceArea(p.getServiceArea());
        vo.setAuditStatus(p.getAuditStatus());
        vo.setAuditRemark(p.getAuditRemark());
        vo.setRatingAvg(p.getRatingAvg());
        vo.setRatingCount(p.getRatingCount());
        vo.setOrderCount(p.getOrderCount());
        vo.setCreateTime(p.getCreateTime());
        return vo;
    }
}
