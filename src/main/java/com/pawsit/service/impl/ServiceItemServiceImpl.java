package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.common.enums.ServiceType;
import com.pawsit.dto.service.ServiceItemRequest;
import com.pawsit.dto.service.ServiceQuery;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.ProviderService;
import com.pawsit.service.ServiceItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ServiceItemServiceImpl implements ServiceItemService {

    private final ServiceItemMapper serviceItemMapper;
    private final VenueMapper venueMapper;
    private final ProviderService providerService;

    @Override
    public PageResult<ServiceItem> publicPage(ServiceQuery query) {
        LambdaQueryWrapper<ServiceItem> wrapper = new LambdaQueryWrapper<ServiceItem>()
                .eq(ServiceItem::getStatus, "ON")
                .orderByDesc(ServiceItem::getId);
        if (StringUtils.hasText(query.getType())) {
            wrapper.eq(ServiceItem::getType, query.getType().trim());
        }
        if (query.getVenueId() != null) {
            wrapper.eq(ServiceItem::getVenueId, query.getVenueId());
        }
        if (query.getProviderId() != null) {
            wrapper.eq(ServiceItem::getProviderId, query.getProviderId());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(ServiceItem::getName, keyword)
                    .or().like(ServiceItem::getDescription, keyword));
        }
        if (query.getMinPrice() != null) {
            wrapper.ge(ServiceItem::getPrice, query.getMinPrice());
        }
        if (query.getMaxPrice() != null) {
            wrapper.le(ServiceItem::getPrice, query.getMaxPrice());
        }
        Page<ServiceItem> page = serviceItemMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(page);
    }

    @Override
    public ServiceItem publicDetail(Long id) {
        ServiceItem item = serviceItemMapper.selectById(id);
        if (item == null || !"ON".equals(item.getStatus())) {
            throw new BusinessException(404, "服务项目不存在或已下架");
        }
        return item;
    }

    @Override
    public PageResult<ServiceItem> myPage(String type, long page, long size) {
        LambdaQueryWrapper<ServiceItem> wrapper = new LambdaQueryWrapper<ServiceItem>()
                .eq(ServiceItem::getProviderId, UserContext.userId())
                .orderByDesc(ServiceItem::getId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(ServiceItem::getType, type.trim());
        }
        return PageResult.of(serviceItemMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Override
    public ServiceItem create(ServiceItemRequest request) {
        providerService.requireApproved(UserContext.userId());
        validateVenue(request);
        ServiceItem item = new ServiceItem();
        BeanUtils.copyProperties(request, item);
        item.setProviderId(UserContext.userId());
        ServiceType type = ServiceType.from(request.getType());
        item.setUnit(type.getUnit());
        if (item.getDurationMinutes() == null) {
            item.setDurationMinutes(60);
        }
        if (item.getMaxPets() == null) {
            item.setMaxPets(1);
        }
        if (!StringUtils.hasText(item.getStatus())) {
            item.setStatus("ON");
        }
        serviceItemMapper.insert(item);
        return item;
    }

    @Override
    public ServiceItem update(Long id, ServiceItemRequest request) {
        ServiceItem item = requireOwned(id);
        validateVenue(request);
        BeanUtils.copyProperties(request, item);
        item.setId(id);
        item.setUnit(ServiceType.from(request.getType()).getUnit());
        serviceItemMapper.updateById(item);
        return serviceItemMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        requireOwned(id);
        serviceItemMapper.deleteById(id);
    }

    private void validateVenue(ServiceItemRequest request) {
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
        if (!venue.getProviderId().equals(UserContext.userId())) {
            throw new BusinessException("只能选择自己名下的寄养场所");
        }
    }

    private ServiceItem requireOwned(Long id) {
        ServiceItem item = serviceItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(404, "服务项目不存在");
        }
        if (!item.getProviderId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权操作该服务项目");
        }
        return item;
    }
}
