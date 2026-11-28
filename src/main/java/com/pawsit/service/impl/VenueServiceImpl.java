package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.dto.venue.VenueQuery;
import com.pawsit.dto.venue.VenueRequest;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.ProviderService;
import com.pawsit.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class VenueServiceImpl implements VenueService {

    private final VenueMapper venueMapper;
    private final ProviderService providerService;

    @Override
    public PageResult<Venue> publicPage(VenueQuery query) {
        LambdaQueryWrapper<Venue> wrapper = new LambdaQueryWrapper<Venue>()
                .eq(Venue::getStatus, "OPEN")
                .orderByDesc(Venue::getId);
        if (StringUtils.hasText(query.getCity())) {
            wrapper.like(Venue::getCity, query.getCity().trim());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Venue::getName, keyword).or().like(Venue::getAddress, keyword));
        }
        Page<Venue> page = venueMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(page);
    }

    @Override
    public Venue publicDetail(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null || !"OPEN".equals(venue.getStatus())) {
            throw new BusinessException(404, "场所不存在或已关闭");
        }
        return venue;
    }

    @Override
    public PageResult<Venue> myPage(long page, long size) {
        Page<Venue> result = venueMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Venue>()
                        .eq(Venue::getProviderId, UserContext.userId())
                        .orderByDesc(Venue::getId));
        return PageResult.of(result);
    }

    @Override
    public Venue create(VenueRequest request) {
        providerService.requireApproved(UserContext.userId());
        Venue venue = new Venue();
        BeanUtils.copyProperties(request, venue);
        venue.setProviderId(UserContext.userId());
        if (venue.getCapacity() == null) {
            venue.setCapacity(5);
        }
        if (!StringUtils.hasText(venue.getStatus())) {
            venue.setStatus("OPEN");
        }
        venueMapper.insert(venue);
        return venue;
    }

    @Override
    public Venue update(Long id, VenueRequest request) {
        Venue venue = requireOwned(id);
        BeanUtils.copyProperties(request, venue);
        venue.setId(id);
        venueMapper.updateById(venue);
        return venueMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        requireOwned(id);
        venueMapper.deleteById(id);
    }

    @Override
    public PageResult<Venue> adminPage(String keyword, String status, long page, long size) {
        LambdaQueryWrapper<Venue> wrapper = new LambdaQueryWrapper<Venue>().orderByDesc(Venue::getId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(Venue::getStatus, status.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String k = keyword.trim();
            wrapper.and(w -> w.like(Venue::getName, k)
                    .or().like(Venue::getAddress, k)
                    .or().like(Venue::getCity, k));
        }
        return PageResult.of(venueMapper.selectPage(new Page<>(page, size), wrapper));
    }

    @Override
    public void adminUpdateStatus(Long id, String status) {
        if (!"OPEN".equals(status) && !"CLOSED".equals(status)) {
            throw new BusinessException("状态只能是 OPEN/CLOSED");
        }
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException(404, "场所不存在");
        }
        venue.setStatus(status);
        venueMapper.updateById(venue);
    }

    private Venue requireOwned(Long id) {
        Venue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException(404, "场所不存在");
        }
        if (!venue.getProviderId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权操作该场所");
        }
        return venue;
    }
}
