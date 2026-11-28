package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.enums.AuditStatus;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.common.enums.ServiceType;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminServiceRequest;
import com.pawsit.dto.admin.AdminVenueRequest;
import com.pawsit.entity.Booking;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.SysUser;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.AdminCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminCatalogServiceImpl implements AdminCatalogService {

    private static final List<String> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING_ACCEPT.name(),
            BookingStatus.ACCEPTED.name(),
            BookingStatus.IN_SERVICE.name(),
            BookingStatus.PENDING_CONFIRM.name()
    );

    private final VenueMapper venueMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final SysUserMapper sysUserMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final BookingMapper bookingMapper;

    @Override
    public Venue createVenue(AdminVenueRequest request) {
        requireApprovedProvider(request.getProviderId());
        Venue venue = new Venue();
        venue.setProviderId(request.getProviderId());
        applyVenue(venue, request);
        venueMapper.insert(venue);
        return venue;
    }

    @Override
    public Venue updateVenue(Long id, AdminVenueRequest request) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException(404, "场所不存在");
        }
        if (!venue.getProviderId().equals(request.getProviderId())) {
            throw new BusinessException("不能变更场所所属服务人员");
        }
        applyVenue(venue, request);
        venueMapper.updateById(venue);
        return venueMapper.selectById(id);
    }

    @Override
    @Transactional
    public void deleteVenue(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException(404, "场所不存在");
        }
        long services = serviceItemMapper.selectCount(new LambdaQueryWrapper<ServiceItem>()
                .eq(ServiceItem::getVenueId, id));
        if (services > 0) {
            throw new BusinessException("该场所下仍有服务项目，请先删除服务项目");
        }
        long activeBookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getVenueId, id)
                .in(Booking::getStatus, ACTIVE_STATUSES));
        if (activeBookings > 0) {
            throw new BusinessException("该场所有进行中的订单，暂不能删除");
        }
        venueMapper.deleteById(id);
    }

    @Override
    public PageResult<ServiceItem> services(String type, Long providerId, String status, long page, long size) {
        LambdaQueryWrapper<ServiceItem> wrapper = new LambdaQueryWrapper<ServiceItem>()
                .orderByDesc(ServiceItem::getId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(ServiceItem::getType, type.trim());
        }
        if (providerId != null) {
            wrapper.eq(ServiceItem::getProviderId, providerId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(ServiceItem::getStatus, status.trim());
        }
        return PageResult.of(serviceItemMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Override
    public ServiceItem createService(AdminServiceRequest request) {
        requireApprovedProvider(request.getProviderId());
        validateVenue(request);
        ServiceItem item = new ServiceItem();
        item.setProviderId(request.getProviderId());
        applyService(item, request);
        serviceItemMapper.insert(item);
        return item;
    }

    @Override
    public ServiceItem updateService(Long id, AdminServiceRequest request) {
        ServiceItem item = serviceItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(404, "服务项目不存在");
        }
        requireApprovedProvider(request.getProviderId());
        validateVenue(request);
        item.setProviderId(request.getProviderId());
        applyService(item, request);
        serviceItemMapper.updateById(item);
        return serviceItemMapper.selectById(id);
    }

    @Override
    @Transactional
    public void deleteService(Long id) {
        ServiceItem item = serviceItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(404, "服务项目不存在");
        }
        long activeBookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getServiceItemId, id)
                .in(Booking::getStatus, ACTIVE_STATUSES));
        if (activeBookings > 0) {
            throw new BusinessException("该服务项目有进行中的订单，暂不能删除");
        }
        serviceItemMapper.deleteById(id);
    }

    private void applyVenue(Venue venue, AdminVenueRequest request) {
        venue.setName(request.getName());
        venue.setCity(request.getCity());
        venue.setAddress(request.getAddress());
        venue.setDescription(request.getDescription());
        venue.setImages(request.getImages());
        venue.setFacilities(request.getFacilities());
        venue.setCapacity(request.getCapacity() == null ? 5 : request.getCapacity());
        venue.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "OPEN");
    }

    private void applyService(ServiceItem item, AdminServiceRequest request) {
        ServiceType type = ServiceType.from(request.getType());
        item.setVenueId(request.getVenueId());
        item.setType(request.getType());
        item.setName(request.getName());
        item.setDescription(request.getDescription());
        item.setPrice(request.getPrice());
        item.setUnit(type.getUnit());
        item.setDurationMinutes(request.getDurationMinutes() == null ? 60 : request.getDurationMinutes());
        item.setMaxPets(request.getMaxPets() == null ? 1 : request.getMaxPets());
        item.setImages(request.getImages());
        item.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "ON");
    }

    private void validateVenue(AdminServiceRequest request) {
        ServiceType type = ServiceType.from(request.getType());
        if (request.getVenueId() == null) {
            if (type == ServiceType.BOARDING) {
                throw new BusinessException("寄养服务必须选择寄养场所");
            }
            return;
        }
        Venue venue = venueMapper.selectById(request.getVenueId());
        if (venue == null) {
            throw new BusinessException("寄养场所不存在");
        }
        if (!venue.getProviderId().equals(request.getProviderId())) {
            throw new BusinessException("场所必须属于所选服务人员");
        }
    }

    private void requireApprovedProvider(Long providerId) {
        SysUser user = sysUserMapper.selectById(providerId);
        if (user == null || !UserRole.PROVIDER.name().equals(user.getRole())) {
            throw new BusinessException("服务人员不存在");
        }
        ProviderProfile profile = providerProfileMapper.selectOne(new LambdaQueryWrapper<ProviderProfile>()
                .eq(ProviderProfile::getUserId, providerId));
        if (profile == null || !AuditStatus.APPROVED.name().equals(profile.getAuditStatus())) {
            throw new BusinessException("服务人员尚未通过审核");
        }
    }
}
