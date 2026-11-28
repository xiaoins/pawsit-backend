package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pawsit.common.BusinessException;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.common.enums.ServiceType;
import com.pawsit.dto.booking.ServiceAvailabilityVO;
import com.pawsit.entity.Booking;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.AvailabilityService;
import com.pawsit.service.ProviderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    private static final List<String> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING_ACCEPT.name(),
            BookingStatus.ACCEPTED.name(),
            BookingStatus.IN_SERVICE.name(),
            BookingStatus.PENDING_CONFIRM.name()
    );

    private static final List<String> SLOT_TIMES = buildSlots();
    private static final int DEFAULT_RANGE_DAYS = 14;
    private static final int MAX_RANGE_DAYS = 60;
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final ServiceItemMapper serviceItemMapper;
    private final VenueMapper venueMapper;
    private final BookingMapper bookingMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final ProviderService providerService;

    @Override
    public ServiceAvailabilityVO availability(Long serviceItemId, LocalDate startDate, LocalDate endDate) {
        ServiceItem item = serviceItemMapper.selectById(serviceItemId);
        if (item == null || !"ON".equals(item.getStatus())) {
            throw new BusinessException(404, "服务项目不存在或已下架");
        }
        providerService.requireApproved(item.getProviderId());

        LocalDate today = LocalDate.now();
        LocalDate rangeStart = startDate == null || startDate.isBefore(today) ? today : startDate;
        LocalDate rangeEnd = endDate == null ? rangeStart.plusDays(DEFAULT_RANGE_DAYS - 1L) : endDate;
        if (rangeEnd.isBefore(rangeStart)) {
            throw new BusinessException("结束日期不能早于开始日期");
        }
        if (ChronoUnit.DAYS.between(rangeStart, rangeEnd) >= MAX_RANGE_DAYS) {
            rangeEnd = rangeStart.plusDays(MAX_RANGE_DAYS - 1L);
        }

        ServiceType type = ServiceType.from(item.getType());
        ServiceAvailabilityVO vo = new ServiceAvailabilityVO();
        vo.setServiceItemId(item.getId());
        vo.setServiceType(item.getType());
        vo.setServiceTypeText(type.getDescription());
        vo.setStartDate(rangeStart);
        vo.setEndDate(rangeEnd);

        if (type == ServiceType.BOARDING) {
            Venue venue = item.getVenueId() == null ? null : venueMapper.selectById(item.getVenueId());
            int capacity = venue == null || venue.getCapacity() == null ? 1 : venue.getCapacity();
            vo.setCapacity(capacity);
            Map<LocalDate, Integer> usage = boardingUsage(item.getVenueId(), rangeStart, rangeEnd);
            List<ServiceAvailabilityVO.DateAvailability> dates = new ArrayList<>();
            for (LocalDate d = rangeStart; !d.isAfter(rangeEnd); d = d.plusDays(1)) {
                int used = usage.getOrDefault(d, 0);
                int remaining = Math.max(0, capacity - used);
                ServiceAvailabilityVO.DateAvailability day = new ServiceAvailabilityVO.DateAvailability();
                day.setDate(d);
                day.setRemaining(remaining);
                day.setAvailable(remaining > 0);
                dates.add(day);
            }
            vo.setDates(dates);
        } else {
            Map<LocalDate, Set<String>> booked = slotUsage(item.getProviderId(), rangeStart, rangeEnd);
            String nowSlot = LocalTime.now().format(HH_MM);
            List<ServiceAvailabilityVO.DateAvailability> dates = new ArrayList<>();
            for (LocalDate d = rangeStart; !d.isAfter(rangeEnd); d = d.plusDays(1)) {
                Set<String> taken = booked.getOrDefault(d, Collections.emptySet());
                List<ServiceAvailabilityVO.SlotAvailability> slots = new ArrayList<>();
                boolean anyAvailable = false;
                for (String time : SLOT_TIMES) {
                    ServiceAvailabilityVO.SlotAvailability slot = new ServiceAvailabilityVO.SlotAvailability();
                    slot.setTime(time);
                    String reason = null;
                    if (d.isEqual(today) && time.compareTo(nowSlot) <= 0) {
                        reason = "PAST";
                    } else if (taken.contains(time)) {
                        reason = "BOOKED";
                    }
                    slot.setAvailable(reason == null);
                    slot.setReason(reason);
                    if (slot.isAvailable()) {
                        anyAvailable = true;
                    }
                    slots.add(slot);
                }
                ServiceAvailabilityVO.DateAvailability day = new ServiceAvailabilityVO.DateAvailability();
                day.setDate(d);
                day.setAvailable(anyAvailable);
                day.setSlots(slots);
                dates.add(day);
            }
            vo.setDates(dates);
        }
        return vo;
    }

    @Override
    public void assertBookable(ServiceItem item, LocalDate startDate, LocalDate endDate, String timeSlot) {
        ServiceType type = ServiceType.from(item.getType());
        LocalDate start = startDate;
        LocalDate end = endDate == null ? startDate : endDate;
        if (type == ServiceType.BOARDING) {
            if (item.getVenueId() == null) {
                throw new BusinessException("寄养服务未配置场所");
            }
            Venue venue = venueMapper.selectOne(new LambdaQueryWrapper<Venue>()
                    .eq(Venue::getId, item.getVenueId())
                    .last("FOR UPDATE"));
            if (venue == null) {
                throw new BusinessException("寄养场所不存在");
            }
            int capacity = venue.getCapacity() == null ? 1 : venue.getCapacity();
            Map<LocalDate, Integer> usage = boardingUsage(venue.getId(), start, end);
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                if (usage.getOrDefault(d, 0) >= capacity) {
                    throw new BusinessException("所选日期 " + d + " 寄养场所已满，请调整日期");
                }
            }
        } else {
            if (!StringUtils.hasText(timeSlot)) {
                throw new BusinessException("请选择上门服务时段");
            }
            ProviderProfile locked = providerProfileMapper.selectOne(new LambdaQueryWrapper<ProviderProfile>()
                    .eq(ProviderProfile::getUserId, item.getProviderId())
                    .last("FOR UPDATE"));
            if (locked == null) {
                throw new BusinessException("服务人员信息不存在");
            }
            String slot = normalizeSlot(timeSlot);
            Map<LocalDate, Set<String>> booked = slotUsage(item.getProviderId(), start, end);
            String nowSlot = LocalTime.now().format(HH_MM);
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                if (d.isEqual(LocalDate.now()) && slot.compareTo(nowSlot) <= 0) {
                    throw new BusinessException("所选时段已过，请重新选择上门时间");
                }
                if (booked.getOrDefault(d, Collections.emptySet()).contains(slot)) {
                    throw new BusinessException("服务时段 " + d + " " + slot + " 已被预约，请选择其他时间");
                }
            }
        }
    }

    private Map<LocalDate, Integer> boardingUsage(Long venueId, LocalDate rangeStart, LocalDate rangeEnd) {
        if (venueId == null) {
            return Collections.emptyMap();
        }
        List<Booking> bookings = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getVenueId, venueId)
                .in(Booking::getStatus, ACTIVE_STATUSES)
                .le(Booking::getStartDate, rangeEnd)
                .ge(Booking::getEndDate, rangeStart));
        Map<LocalDate, Integer> usage = new HashMap<>();
        for (Booking booking : bookings) {
            LocalDate from = booking.getStartDate().isBefore(rangeStart) ? rangeStart : booking.getStartDate();
            LocalDate to = booking.getEndDate() == null
                    ? booking.getStartDate()
                    : booking.getEndDate().minusDays(1);
            if (to.isBefore(booking.getStartDate())) {
                to = booking.getStartDate();
            }
            if (to.isAfter(rangeEnd)) {
                to = rangeEnd;
            }
            if (from.isAfter(to)) {
                continue;
            }
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                usage.merge(d, 1, Integer::sum);
            }
        }
        return usage;
    }

    private Map<LocalDate, Set<String>> slotUsage(Long providerId, LocalDate rangeStart, LocalDate rangeEnd) {
        List<Booking> bookings = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getProviderId, providerId)
                .in(Booking::getStatus, ACTIVE_STATUSES)
                .in(Booking::getServiceType, List.of(ServiceType.HOME_FEEDING.name(), ServiceType.DOG_WALK.name()))
                .le(Booking::getStartDate, rangeEnd)
                .ge(Booking::getEndDate, rangeStart));
        Map<LocalDate, Set<String>> booked = new HashMap<>();
        for (Booking booking : bookings) {
            if (!StringUtils.hasText(booking.getTimeSlot())) {
                continue;
            }
            String slot = normalizeSlot(booking.getTimeSlot());
            LocalDate from = booking.getStartDate().isBefore(rangeStart) ? rangeStart : booking.getStartDate();
            LocalDate to = booking.getEndDate() == null ? booking.getStartDate() : booking.getEndDate();
            if (to.isAfter(rangeEnd)) {
                to = rangeEnd;
            }
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                booked.computeIfAbsent(d, k -> new HashSet<>()).add(slot);
            }
        }
        return booked;
    }

    private String normalizeSlot(String timeSlot) {
        String value = timeSlot.trim();
        int dash = value.indexOf('-');
        return dash > 0 ? value.substring(0, dash).trim() : value;
    }

    private static List<String> buildSlots() {
        List<String> slots = new ArrayList<>();
        for (int minutes = 8 * 60; minutes <= 21 * 60; minutes += 30) {
            slots.add(String.format("%02d:%02d", minutes / 60, minutes % 60));
        }
        return Collections.unmodifiableList(slots);
    }
}
